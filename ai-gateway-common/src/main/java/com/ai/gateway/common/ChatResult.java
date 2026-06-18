package com.ai.gateway.common;

import java.math.BigDecimal;

public record ChatResult(
        String requestId,
        String traceId,
        String modelCode,
        String content,
        int promptTokens,
        int completionTokens,
        int totalTokens,
        BigDecimal cost
) {
}

