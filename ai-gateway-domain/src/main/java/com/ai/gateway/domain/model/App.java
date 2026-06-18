package com.ai.gateway.domain.model;

import java.time.LocalDateTime;
import java.util.Set;

public record App(
        Long id,
        Long tenantId,
        String appCode,
        String appName,
        String apiKeyHash,
        String apiSecretHash,
        int status,
        int rateLimitQps,
        int dailyQuota,
        Set<String> allowedModels,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

