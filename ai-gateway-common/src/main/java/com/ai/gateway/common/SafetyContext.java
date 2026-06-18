package com.ai.gateway.common;

public record SafetyContext(
        Long tenantId,
        Long appId,
        String scene,
        String userId
) {
}

