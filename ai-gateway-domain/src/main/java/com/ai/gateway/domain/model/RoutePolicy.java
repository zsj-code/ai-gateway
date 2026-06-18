package com.ai.gateway.domain.model;

import java.time.LocalDateTime;

public record RoutePolicy(
        Long id,
        Long tenantId,
        String policyCode,
        String policyName,
        String scene,
        int priority,
        String routeConfig,
        String fallbackConfig,
        int status,
        int version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

