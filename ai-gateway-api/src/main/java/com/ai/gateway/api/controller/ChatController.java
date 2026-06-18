package com.ai.gateway.api.controller;

import com.ai.gateway.application.AiGatewayApplicationService;
import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatChunk;
import com.ai.gateway.common.ChatMessage;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.common.EmbeddingCommand;
import com.ai.gateway.common.EmbeddingResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

    public ChatController(AiGatewayApplicationService aiGatewayApplicationService) {
        this.aiGatewayApplicationService = aiGatewayApplicationService;
    }

    @PostMapping("/chat/completions")
    public Mono<ApiResponse<ChatResult>> chat(@Valid @RequestBody ChatHttpRequest request) {
        return aiGatewayApplicationService.chat(request.toCommand())
                .map(ApiResponse::success);
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ChatChunk> stream(@Valid @RequestBody ChatHttpRequest request) {
        return aiGatewayApplicationService.streamChat(request.toCommand());
    }

    @PostMapping("/embeddings")
    public Mono<ApiResponse<EmbeddingResult>> embeddings(@Valid @RequestBody EmbeddingHttpRequest request) {
        return aiGatewayApplicationService.embed(request.toCommand())
                .map(ApiResponse::success);
    }

    public record ChatHttpRequest(
            @NotNull Long tenantId,
            @NotNull Long appId,
            @NotBlank String userId,
            @NotBlank String scene,
            String modelCode,
            @NotEmpty List<@Valid MessageItem> messages,
            Map<String, Object> variables,
            Boolean stream,
            BigDecimal maxCost,
            Integer maxLatencyMs
    ) {
        public ChatCommand toCommand() {
            return new ChatCommand(
                    tenantId,
                    appId,
                    userId,
                    scene,
                    modelCode,
                    messages == null ? List.of() : messages.stream().map(MessageItem::toMessage).toList(),
                    variables == null ? Map.of() : variables,
                    Boolean.TRUE.equals(stream),
                    UUID.randomUUID().toString().replace("-", ""),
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
            @NotNull Long tenantId,
            @NotNull Long appId,
            @NotBlank String userId,
            String modelCode,
            @NotEmpty List<@NotBlank String> texts
    ) {
        public EmbeddingCommand toCommand() {
            return new EmbeddingCommand(tenantId, appId, userId, modelCode, texts, UUID.randomUUID().toString().replace("-", ""));
        }
    }
}

