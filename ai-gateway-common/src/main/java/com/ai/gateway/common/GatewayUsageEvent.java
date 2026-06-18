package com.ai.gateway.common;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record GatewayUsageEvent(
        String eventId,
        String requestId,
        String traceId,
        Long tenantId,
        Long appId,
        String modelCode,
        LocalDate statDate,
        long requestCount,
        long promptTokens,
        long completionTokens,
        long totalTokens,
        BigDecimal totalCost,
        String resultCode,
        LocalDateTime createdAt
) {
}

