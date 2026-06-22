package com.ai.gateway.domain.model;

import java.time.LocalDateTime;

public record ModelProvider(
        Long id,
        String providerCode,
        String providerName,
        String providerType,
        String baseUrl,
        String authType,
        String authConfig,
        int status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

