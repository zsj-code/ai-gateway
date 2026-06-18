package com.ai.gateway.common;

import java.math.BigDecimal;
import java.util.List;

public record GatewayDynamicSnapshot(
        String routeDefaultModelCode,
        String routeFallbackModelCode,
        String promptCode,
        Integer maxLatencyMs,
        BigDecimal maxCost,
        Integer quotaQps,
        List<String> blockedPatterns,
        String langchain4jMode
) {
}

