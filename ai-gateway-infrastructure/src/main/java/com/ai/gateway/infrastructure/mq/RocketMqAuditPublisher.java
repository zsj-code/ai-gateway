package com.ai.gateway.infrastructure.mq;

import com.ai.gateway.application.support.AuditPublisher;
import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.common.GatewayAuditEvent;
import com.ai.gateway.common.GatewayUsageEvent;
import com.ai.gateway.infrastructure.config.RocketMqProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class RocketMqAuditPublisher implements AuditPublisher {
    private final RocketMQTemplate rocketMQTemplate;
    private final RocketMqProperties properties;
    private final ObjectMapper objectMapper;

    public RocketMqAuditPublisher(RocketMQTemplate rocketMQTemplate, RocketMqProperties properties, ObjectMapper objectMapper) {
        this.rocketMQTemplate = rocketMQTemplate;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> publishSuccess(ChatCommand command, ChatResult result) {
        return Mono.fromRunnable(() -> {
            sendAudit(command, result, "SUCCESS", "ok", false);
            sendUsage(command, result.promptTokens(), result.completionTokens(), result.totalTokens(), result.cost(), "SUCCESS");
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    @Override
    public Mono<Void> publishFailure(ChatCommand command, Throwable error) {
        return Mono.fromRunnable(() -> {
            sendAudit(command, null, "FAILED", error.getMessage(), true);
            sendUsage(command, 0, 0, 0, BigDecimal.ZERO, "FAILED");
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    @Override
    public Mono<Void> publishStreamComplete(ChatCommand command) {
        return Mono.empty();
    }

    private void sendAudit(ChatCommand command, ChatResult result, String resultCode, String resultMsg, boolean safetyFlag) {
        GatewayAuditEvent event = new GatewayAuditEvent(
                eventId(),
                command.traceId(),
                result == null ? command.traceId() : result.requestId(),
                command.tenantId(),
                command.appId(),
                command.userId(),
                command.scene(),
                "rocketmq-provider",
                result == null ? command.modelCode() : result.modelCode(),
                stringify(command),
                result == null ? "" : result.content(),
                result == null ? 0 : result.promptTokens(),
                result == null ? 0 : result.completionTokens(),
                result == null ? 0 : result.totalTokens(),
                result == null ? BigDecimal.ZERO : result.cost(),
                0,
                resultCode,
                resultMsg,
                safetyFlag,
                LocalDateTime.now()
        );
        rocketMQTemplate.convertAndSend(properties.getAuditTopic(), toJson(event));
    }

    private void sendUsage(ChatCommand command,
                           long promptTokens,
                           long completionTokens,
                           long totalTokens,
                           BigDecimal totalCost,
                           String resultCode) {
        GatewayUsageEvent event = new GatewayUsageEvent(
                eventId(),
                command.traceId(),
                command.traceId(),
                command.tenantId(),
                command.appId(),
                command.modelCode(),
                LocalDate.now(),
                1,
                promptTokens,
                completionTokens,
                totalTokens,
                totalCost,
                resultCode,
                LocalDateTime.now()
        );
        rocketMQTemplate.convertAndSend(properties.getUsageTopic(), toJson(event));
    }

    private String stringify(ChatCommand command) {
        StringBuilder builder = new StringBuilder();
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

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize RocketMQ event", ex);
        }
    }

    private String eventId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
