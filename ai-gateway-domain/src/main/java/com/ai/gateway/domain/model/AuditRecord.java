package com.ai.gateway.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AuditRecord(
        Long id,
        String traceId,
        String requestId,
        Long tenantId,
        Long appId,
        String userId,
        String scene,
        String providerCode,
        String modelCode,
        String requestInput,
        String requestOutput,
        int promptTokens,
        int completionTokens,
        int totalTokens,
        BigDecimal cost,
        int latencyMs,
        String resultCode,
        String resultMsg,
        boolean safetyFlag,
        LocalDateTime createdAt
) {
}

