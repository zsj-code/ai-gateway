package com.ai.gateway.api.controller;

import com.ai.gateway.application.AiGatewayApplicationService;
import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatChunk;
import com.ai.gateway.common.ChatMessage;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.common.EmbeddingCommand;
import com.ai.gateway.common.EmbeddingResult;
import com.ai.gateway.common.GatewayException;
import com.ai.gateway.common.StopChatCommand;
import com.ai.gateway.common.StopChatResult;
import com.ai.gateway.domain.model.App;
import com.ai.gateway.domain.model.Tenant;
import com.ai.gateway.domain.port.AppRepository;
import com.ai.gateway.domain.port.TenantRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/v1")
@Validated
public class ChatController {
    private final AiGatewayApplicationService aiGatewayApplicationService;
    private final TenantRepository tenantRepository;
    private final AppRepository appRepository;

    public ChatController(AiGatewayApplicationService aiGatewayApplicationService,
                          TenantRepository tenantRepository,
                          AppRepository appRepository) {
        this.aiGatewayApplicationService = aiGatewayApplicationService;
        this.tenantRepository = tenantRepository;
        this.appRepository = appRepository;
    }

    @PostMapping("/chat/completions")
    public Mono<ApiResponse<ChatResult>> chat(@RequestHeader("X-Tenant-Code") String tenantCode,
                                              @RequestHeader("X-App-Code") String appCode,
                                              @RequestHeader(name = "X-User-Id", required = false) String userId,
                                              @Valid @RequestBody ChatHttpRequest request) {
        return resolveInvocationContext(tenantCode, appCode, userId)
                .map(context -> request.toCommand(context))
                .flatMap(aiGatewayApplicationService::chat)
                .map(ApiResponse::success);
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ChatChunk> stream(@RequestHeader("X-Tenant-Code") String tenantCode,
                                  @RequestHeader("X-App-Code") String appCode,
                                  @RequestHeader(name = "X-User-Id", required = false) String userId,
                                  @Valid @RequestBody ChatHttpRequest request) {
        return resolveInvocationContext(tenantCode, appCode, userId)
                .map(context -> request.toCommand(context))
                .flatMapMany(aiGatewayApplicationService::streamChat);
    }

    @PostMapping("/chat/stop")
    public Mono<ApiResponse<StopChatResult>> stop(@Valid @RequestBody StopChatHttpRequest request) {
        return aiGatewayApplicationService.stopChat(request.toCommand())
                .map(ApiResponse::success);
    }

    @PostMapping("/embeddings")
    public Mono<ApiResponse<EmbeddingResult>> embeddings(@RequestHeader("X-Tenant-Code") String tenantCode,
                                                          @RequestHeader("X-App-Code") String appCode,
                                                          @RequestHeader(name = "X-User-Id", required = false) String userId,
                                                          @Valid @RequestBody EmbeddingHttpRequest request) {
        return resolveInvocationContext(tenantCode, appCode, userId)
                .map(context -> request.toCommand(context))
                .flatMap(aiGatewayApplicationService::embed)
                .map(ApiResponse::success);
    }

    public record ChatHttpRequest(
            @NotBlank String scene,
            String traceId,
            String modelCode,
            String systemPrompt,
            String userPrompt,
            List<@Valid MessageItem> messages,
            Map<String, Object> variables,
            Boolean stream,
            BigDecimal maxCost,
            Integer maxLatencyMs
    ) {
        public ChatCommand toCommand(InvocationContext context) {
            return new ChatCommand(
                    context.tenantId(),
                    context.appId(),
                    context.userId(),
                    scene,
                    modelCode,
                    systemPrompt,
                    userPrompt,
                    messages == null ? List.of() : messages.stream().map(MessageItem::toMessage).toList(),
                    variables == null ? Map.of() : variables,
                    Boolean.TRUE.equals(stream),
                    traceId != null && !traceId.isBlank() ? traceId : UUID.randomUUID().toString().replace("-", ""),
                    maxCost,
                    maxLatencyMs
            );
        }
    }

    public record MessageItem(
            @NotBlank String role,
            @NotBlank String content
    ) {
        private ChatMessage toMessage() {
            return new ChatMessage(role, content);
        }
    }

    public record EmbeddingHttpRequest(
            String modelCode,
            @NotEmpty List<@NotBlank String> texts
    ) {
        public EmbeddingCommand toCommand(InvocationContext context) {
            return new EmbeddingCommand(context.tenantId(), context.appId(), context.userId(), modelCode, texts, UUID.randomUUID().toString().replace("-", ""));
        }
    }

    public record StopChatHttpRequest(
            @NotBlank String traceId
    ) {
        public StopChatCommand toCommand() {
            return new StopChatCommand(traceId);
        }
    }

    private Mono<InvocationContext> resolveInvocationContext(String tenantCode, String appCode, String userId) {
        return Mono.fromCallable(() -> {
            String normalizedTenantCode = normalizeHeader(tenantCode, "X-Tenant-Code");
            String normalizedAppCode = normalizeHeader(appCode, "X-App-Code");
            String normalizedUserId = userId == null || userId.isBlank() ? "anonymous" : userId.trim();

            Tenant tenant = tenantRepository.findByCode(normalizedTenantCode)
                    .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "tenant not found"));
            App app = appRepository.findByAppCode(normalizedAppCode)
                    .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "app not found"));
            if (!tenant.id().equals(app.tenantId())) {
                throw new GatewayException(ErrorCode.BAD_REQUEST, "tenantCode/appCode mismatch");
            }
            return new InvocationContext(tenant.id(), app.id(), normalizedUserId);
        });
    }

    private String normalizeHeader(String value, String headerName) {
        if (value == null || value.isBlank()) {
            throw new GatewayException(ErrorCode.BAD_REQUEST, headerName + " is required");
        }
        return value.trim();
    }

    private record InvocationContext(Long tenantId, Long appId, String userId) {
    }
}

