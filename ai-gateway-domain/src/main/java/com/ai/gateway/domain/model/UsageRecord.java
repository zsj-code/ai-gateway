package com.ai.gateway.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record UsageRecord(
        Long id,
        Long tenantId,
        Long appId,
        String modelCode,
        LocalDate statDate,
        long requestCount,
        long promptTokens,
        long completionTokens,
        long totalTokens,
        BigDecimal totalCost,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

