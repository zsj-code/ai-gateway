package com.ai.gateway.common;

public record QuotaContext(
        Long tenantId,
        Long appId,
        String quotaType,
        long requestedAmount
) {
}

