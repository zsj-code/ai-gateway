package com.ai.gateway.application.support;

import com.ai.gateway.application.AiGatewayApplicationService;
import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatChunk;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.common.EmbeddingCommand;
import com.ai.gateway.common.EmbeddingResult;
import com.ai.gateway.common.GatewayException;
import com.ai.gateway.common.ModelClient;
import com.ai.gateway.common.GatewayDynamicConfigService;
import com.ai.gateway.common.GatewayDynamicSnapshot;
import com.ai.gateway.common.QuotaContext;
import com.ai.gateway.common.QuotaDecision;
import com.ai.gateway.common.PromptRenderContext;
import com.ai.gateway.common.RenderedPrompt;
import com.ai.gateway.common.RouteContext;
import com.ai.gateway.common.RoutedModel;
import com.ai.gateway.common.SafetyCheckResult;
import com.ai.gateway.common.SafetyContext;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.domain.service.ModelRouteDomainService;
import com.ai.gateway.domain.service.PromptRenderDomainService;
import com.ai.gateway.domain.service.QuotaDomainService;
import com.ai.gateway.domain.service.SafetyDomainService;
import com.ai.gateway.domain.port.PromptTemplateRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Objects;

@Service
public class DefaultAiGatewayApplicationService implements AiGatewayApplicationService {
    private final QuotaDomainService quotaDomainService;
    private final SafetyDomainService safetyDomainService;
    private final ModelRouteDomainService modelRouteDomainService;
    private final PromptRenderDomainService promptRenderDomainService;
    private final PromptTemplateRepository promptTemplateRepository;
    private final ModelClient modelClient;
    private final AuditPublisher auditPublisher;
    private final GatewayDynamicConfigService gatewayDynamicConfigService;

    public DefaultAiGatewayApplicationService(QuotaDomainService quotaDomainService,
                                              SafetyDomainService safetyDomainService,
                                              ModelRouteDomainService modelRouteDomainService,
                                              PromptRenderDomainService promptRenderDomainService,
                                              PromptTemplateRepository promptTemplateRepository,
                                              ModelClient modelClient,
                                              AuditPublisher auditPublisher,
                                              GatewayDynamicConfigService gatewayDynamicConfigService) {
        this.quotaDomainService = quotaDomainService;
        this.safetyDomainService = safetyDomainService;
        this.modelRouteDomainService = modelRouteDomainService;
        this.promptRenderDomainService = promptRenderDomainService;
        this.promptTemplateRepository = promptTemplateRepository;
        this.modelClient = modelClient;
        this.auditPublisher = auditPublisher;
        this.gatewayDynamicConfigService = gatewayDynamicConfigService;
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
                .doFinally(signal -> auditPublisher.publishStreamComplete(command).subscribe());
    }

    @Override
    public Mono<EmbeddingResult> embed(EmbeddingCommand command) {
        return Mono.fromCallable(() -> {
            GatewayDynamicSnapshot snapshot = gatewayDynamicConfigService.current();
            String modelCode = command.modelCode() != null && !command.modelCode().isBlank()
                    ? command.modelCode()
                    : snapshot.routeDefaultModelCode();
            RoutedModel routedModel = new RoutedModel("default-provider", modelCode, modelCode, true, false);
            return routedModel;
        }).subscribeOn(Schedulers.boundedElastic()).flatMap(routedModel -> modelClient.embed(command, routedModel));
    }

    private Mono<PreparedExecution> execute(ChatCommand command) {
        return Mono.fromCallable(() -> {
            validate(command);

            QuotaDecision quotaDecision = quotaDomainService.check(new QuotaContext(command.tenantId(), command.appId(), "request", 1));
            if (!quotaDecision.allowed()) {
                throw new GatewayException(ErrorCode.TOO_MANY_REQUESTS, quotaDecision.reason());
            }

            String input = command.messages() == null ? "" : command.messages().stream()
                    .map(msg -> Objects.toString(msg.content(), ""))
                    .reduce("", (a, b) -> a + "\n" + b);

            SafetyCheckResult safetyCheckResult = safetyDomainService.evaluateInput(input, new SafetyContext(command.tenantId(), command.appId(), command.scene(), command.userId()));
            if (!safetyCheckResult.allowed()) {
                throw new GatewayException(ErrorCode.FORBIDDEN, safetyCheckResult.reason());
            }

            GatewayDynamicSnapshot snapshot = gatewayDynamicConfigService.current();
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
                    snapshot.promptCode(),
                    loadTemplate(command),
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
    }

    private String loadTemplate(ChatCommand command) {
        String promptCode = gatewayDynamicConfigService.current().promptCode();
        return promptTemplateRepository.findLatestByTenantAndCode(command.tenantId(), promptCode)
                .map(template -> template.content())
                .orElse("请基于用户消息完成对话。");
    }

    private record PreparedExecution(RoutedModel routedModel, RenderedPrompt renderedPrompt) {
    }
}
