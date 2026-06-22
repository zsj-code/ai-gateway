package com.ai.gateway.application.support;

import com.ai.gateway.application.AiGatewayApplicationService;
import com.ai.gateway.common.ChatChunk;
import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.common.EmbeddingCommand;
import com.ai.gateway.common.EmbeddingResult;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.common.GatewayDynamicConfigService;
import com.ai.gateway.common.GatewayDynamicSnapshot;
import com.ai.gateway.common.GatewayException;
import com.ai.gateway.common.ModelClient;
import com.ai.gateway.common.PromptRenderContext;
import com.ai.gateway.common.RenderedPrompt;
import com.ai.gateway.common.RouteContext;
import com.ai.gateway.common.RoutedModel;
import com.ai.gateway.common.QuotaContext;
import com.ai.gateway.common.QuotaDecision;
import com.ai.gateway.common.SafetyCheckResult;
import com.ai.gateway.common.SafetyContext;
import com.ai.gateway.common.StopChatCommand;
import com.ai.gateway.common.StopChatResult;
import com.ai.gateway.common.StreamCancellationRegistry;
import com.ai.gateway.domain.model.App;
import com.ai.gateway.domain.port.AppRepository;
import com.ai.gateway.domain.service.ModelRouteDomainService;
import com.ai.gateway.domain.service.PromptRenderDomainService;
import com.ai.gateway.domain.service.QuotaDomainService;
import com.ai.gateway.domain.service.SafetyDomainService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
public class DefaultAiGatewayApplicationService implements AiGatewayApplicationService {
    private final QuotaDomainService quotaDomainService;
    private final SafetyDomainService safetyDomainService;
    private final ModelRouteDomainService modelRouteDomainService;
    private final PromptRenderDomainService promptRenderDomainService;
    private final AppRepository appRepository;
    private final ModelClient modelClient;
    private final AuditPublisher auditPublisher;
    private final GatewayDynamicConfigService gatewayDynamicConfigService;
    private final StreamCancellationRegistry streamCancellationRegistry;

    public DefaultAiGatewayApplicationService(QuotaDomainService quotaDomainService,
                                              SafetyDomainService safetyDomainService,
                                              ModelRouteDomainService modelRouteDomainService,
                                              PromptRenderDomainService promptRenderDomainService,
                                              AppRepository appRepository,
                                              ModelClient modelClient,
                                              AuditPublisher auditPublisher,
                                              GatewayDynamicConfigService gatewayDynamicConfigService,
                                              StreamCancellationRegistry streamCancellationRegistry) {
        this.quotaDomainService = quotaDomainService;
        this.safetyDomainService = safetyDomainService;
        this.modelRouteDomainService = modelRouteDomainService;
        this.promptRenderDomainService = promptRenderDomainService;
        this.appRepository = appRepository;
        this.modelClient = modelClient;
        this.auditPublisher = auditPublisher;
        this.gatewayDynamicConfigService = gatewayDynamicConfigService;
        this.streamCancellationRegistry = streamCancellationRegistry;
    }

    @Override
    public Mono<ChatResult> chat(ChatCommand command) {
        return execute(command)
                .flatMap(rendered -> modelClient.chat(command, rendered.renderedPrompt(), rendered.routedModel()))
                .flatMap(result -> auditPublisher.publishSuccess(command, result).thenReturn(result))
                .onErrorResume(ex -> auditPublisher.publishFailure(command, ex).then(Mono.error(ex)));
    }

    @Override
    public Flux<ChatChunk> streamChat(ChatCommand command) {
        return execute(command)
                .flatMapMany(rendered -> modelClient.stream(command, rendered.renderedPrompt(), rendered.routedModel()))
                .doFinally(signal -> {
                    streamCancellationRegistry.clear(command.traceId());
                    auditPublisher.publishStreamComplete(command).subscribe();
                });
    }

    @Override
    public Mono<StopChatResult> stopChat(StopChatCommand command) {
        return Mono.fromCallable(() -> {
            boolean cancelled = streamCancellationRegistry.cancel(command.traceId());
            return new StopChatResult(command.traceId(), cancelled);
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<EmbeddingResult> embed(EmbeddingCommand command) {
        return Mono.fromCallable(() -> {
            GatewayDynamicSnapshot snapshot = gatewayDynamicConfigService.current();
            String preferredModelCode = command.modelCode() != null && !command.modelCode().isBlank()
                    ? command.modelCode()
                    : snapshot.routeDefaultModelCode();
            return modelRouteDomainService.chooseModel(new RouteContext(
                    command.tenantId(),
                    command.appId(),
                    "embed",
                    preferredModelCode,
                    snapshot.maxLatencyMs(),
                    snapshot.maxCost()
            ));
        }).subscribeOn(Schedulers.boundedElastic()).flatMap(routedModel -> modelClient.embed(command, routedModel));
    }

    private Mono<PreparedExecution> execute(ChatCommand command) {
        return Mono.fromCallable(() -> {
            validate(command);

            QuotaDecision quotaDecision = quotaDomainService.check(new QuotaContext(command.tenantId(), command.appId(), "request", 1));
            if (!quotaDecision.allowed()) {
                throw new GatewayException(ErrorCode.TOO_MANY_REQUESTS, quotaDecision.reason());
            }

            String input = Stream.concat(
                            Stream.of(command.systemPrompt(), command.userPrompt()),
                            command.messages() == null ? Stream.empty() : command.messages().stream().map(msg -> msg == null ? null : msg.content())
                    )
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(text -> !text.isBlank())
                    .reduce("", (a, b) -> a.isBlank() ? b : a + "\n" + b);

            SafetyCheckResult safetyCheckResult = safetyDomainService.evaluateInput(input, new SafetyContext(command.tenantId(), command.appId(), command.scene(), command.userId()));
            if (!safetyCheckResult.allowed()) {
                throw new GatewayException(ErrorCode.FORBIDDEN, safetyCheckResult.reason());
            }

            GatewayDynamicSnapshot snapshot = gatewayDynamicConfigService.current();
            App app = appRepository.findById(command.appId())
                    .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "app not found"));

            RouteContext routeContext = new RouteContext(
                    command.tenantId(),
                    command.appId(),
                    command.scene(),
                    command.modelCode(),
                    command.maxLatencyMs() != null ? command.maxLatencyMs() : snapshot.maxLatencyMs(),
                    command.maxCost() != null ? command.maxCost() : snapshot.maxCost()
            );
            RoutedModel routedModel = modelRouteDomainService.chooseModel(routeContext);

            PromptRenderContext promptRenderContext = new PromptRenderContext(
                    "request",
                    composePrompt(command),
                    command.systemPrompt(),
                    command.userPrompt(),
                    command.messages(),
                    command.variables()
            );
            RenderedPrompt renderedPrompt = promptRenderDomainService.render(promptRenderContext);

            return new PreparedExecution(routedModel, renderedPrompt);
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private void validate(ChatCommand command) {
        if (command == null || command.tenantId() == null || command.appId() == null) {
            throw new GatewayException(ErrorCode.BAD_REQUEST, "tenantId/appId is required");
        }
        boolean hasSystemPrompt = command.systemPrompt() != null && !command.systemPrompt().isBlank();
        boolean hasUserPrompt = command.userPrompt() != null && !command.userPrompt().isBlank();
        boolean hasMessages = command.messages() != null && command.messages().stream()
                .filter(Objects::nonNull)
                .anyMatch(message -> message.content() != null && !message.content().isBlank());
        if (!hasSystemPrompt && !hasUserPrompt && !hasMessages) {
            throw new GatewayException(ErrorCode.BAD_REQUEST, "systemPrompt/userPrompt/messages must not all be empty");
        }
    }

    private String composePrompt(ChatCommand command) {
        StringBuilder builder = new StringBuilder();
        // Keep the canonical order stable: system rules -> conversation history -> current-turn user instruction.
        appendSection(builder, "system", command.systemPrompt());
        if (command.messages() != null) {
            for (var message : command.messages()) {
                if (message == null) {
                    continue;
                }
                appendSection(builder, message.role(), message.content());
            }
        }
        appendSection(builder, "user", command.userPrompt());
        return builder.toString();
    }

    private void appendSection(StringBuilder builder, String role, String content) {
        if (content == null || content.isBlank()) {
            return;
        }
        if (builder.length() > 0) {
            builder.append("\n\n");
        }
        builder.append("[").append(role == null || role.isBlank() ? "user" : role.trim()).append("] ")
                .append(content.trim());
    }

    private record PreparedExecution(RoutedModel routedModel, RenderedPrompt renderedPrompt) {
    }
}
