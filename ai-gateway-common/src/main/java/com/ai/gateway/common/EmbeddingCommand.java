package com.ai.gateway.common;

import java.util.List;

public record EmbeddingCommand(
        Long tenantId,
        Long appId,
        String userId,
        String modelCode,
        List<String> texts,
        String traceId
) {
}

