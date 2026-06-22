package com.ai.gateway.application.support;

import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.domain.model.AuditRecord;
import com.ai.gateway.domain.port.AuditRecordRepository;
import com.ai.gateway.domain.model.UsageRecord;
import com.ai.gateway.domain.port.UsageRecordRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@ConditionalOnProperty(prefix = "ai.gateway.mq", name = "mode", havingValue = "local", matchIfMissing = true)
public class DefaultAuditPublisher implements AuditPublisher {
    private final AuditRecordRepository auditRecordRepository;
    private final UsageRecordRepository usageRecordRepository;

    public DefaultAuditPublisher(AuditRecordRepository auditRecordRepository,
                                UsageRecordRepository usageRecordRepository) {
        this.auditRecordRepository = auditRecordRepository;
        this.usageRecordRepository = usageRecordRepository;
    }

    @Override
    public Mono<Void> publishSuccess(ChatCommand command, ChatResult result) {
        return Mono.fromRunnable(() -> {
            persistAudit(command, result, "SUCCESS", "ok", false);
            persistUsage(command, result.promptTokens(), result.completionTokens(), result.totalTokens(), result.cost());
        }).then();
    }

    @Override
    public Mono<Void> publishFailure(ChatCommand command, Throwable error) {
        return Mono.fromRunnable(() -> {
            persistAudit(command, null, "FAILED", error.getMessage(), true);
            persistUsage(command, 0, 0, 0, java.math.BigDecimal.ZERO);
        }).then();
    }

    @Override
    public Mono<Void> publishStreamComplete(ChatCommand command) {
        return Mono.empty();
    }

    private void persistAudit(ChatCommand command, ChatResult result, String resultCode, String resultMsg, boolean safetyFlag) {
        auditRecordRepository.save(new AuditRecord(
                null,
                command.traceId(),
                result == null ? command.traceId() : result.requestId(),
                command.tenantId(),
                command.appId(),
                command.userId(),
                command.scene(),
                "default-provider",
                result == null ? command.modelCode() : result.modelCode(),
                stringify(command),
                result == null ? "" : result.content(),
                result == null ? 0 : result.promptTokens(),
                result == null ? 0 : result.completionTokens(),
                result == null ? 0 : result.totalTokens(),
                result == null ? java.math.BigDecimal.ZERO : result.cost(),
                0,
                resultCode,
                resultMsg,
                safetyFlag,
                LocalDateTime.now()
        ));
    }

    private void persistUsage(ChatCommand command,
                              long promptTokens,
                              long completionTokens,
                              long totalTokens,
                              java.math.BigDecimal totalCost) {
        LocalDate statDate = LocalDate.now();
        UsageRecord current = usageRecordRepository.findByStatDate(command.tenantId(), command.appId(), command.modelCode(), statDate)
                .orElse(new UsageRecord(null, command.tenantId(), command.appId(), command.modelCode(), statDate, 0, 0, 0, 0, java.math.BigDecimal.ZERO, LocalDateTime.now(), LocalDateTime.now()));
        UsageRecord next = new UsageRecord(
                current.id(),
                current.tenantId(),
                current.appId(),
                current.modelCode(),
                current.statDate(),
                current.requestCount() + 1,
                current.promptTokens() + promptTokens,
                current.completionTokens() + completionTokens,
                current.totalTokens() + totalTokens,
                current.totalCost() == null ? totalCost : current.totalCost().add(totalCost),
                current.createdAt(),
                LocalDateTime.now()
        );
        usageRecordRepository.upsertDailyUsage(next);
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
}
