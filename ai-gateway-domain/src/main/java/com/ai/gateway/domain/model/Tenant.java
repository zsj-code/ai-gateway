package com.ai.gateway.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Tenant(
        Long id,
        String tenantCode,
        String tenantName,
        int status,
        BigDecimal dailyBudget,
        BigDecimal monthlyBudget,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

