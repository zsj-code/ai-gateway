package com.ai.gateway.common;

import java.math.BigDecimal;

public record RouteContext(
        Long tenantId,
        Long appId,
        String scene,
        String preferredModelCode,
        Integer maxLatencyMs,
        BigDecimal maxCost
) {
}

