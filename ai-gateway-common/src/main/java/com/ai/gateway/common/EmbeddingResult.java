package com.ai.gateway.common;

import java.util.List;

public record EmbeddingResult(
        String requestId,
        String traceId,
        String modelCode,
        List<List<Double>> vectors
) {
}

