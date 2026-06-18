package com.ai.gateway.common;

public record SafetyCheckResult(
        boolean allowed,
        String action,
        String reason
) {
    public static SafetyCheckResult pass() {
        return new SafetyCheckResult(true, "PASS", "ok");
    }
}

