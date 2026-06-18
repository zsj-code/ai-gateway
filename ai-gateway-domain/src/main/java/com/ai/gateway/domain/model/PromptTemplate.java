package com.ai.gateway.domain.model;

import java.time.LocalDateTime;

public record PromptTemplate(
        Long id,
        Long tenantId,
        String promptCode,
        String promptName,
        String promptType,
        String content,
        String variablesJson,
        int version,
        int status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

