package com.ai.gateway.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ModelDefinition(
        Long id,
        Long providerId,
        String modelCode,
        String modelName,
        String modelType,
        int contextWindow,
        int maxOutputTokens,
        boolean supportsStreaming,
        boolean supportsTools,
        boolean supportsEmbeddings,
        String currencyCode,
        String currencyName,
        BigDecimal inputTokenPrice,
        BigDecimal outputTokenPrice,
        int status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

