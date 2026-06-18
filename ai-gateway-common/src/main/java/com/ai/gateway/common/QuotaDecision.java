package com.ai.gateway.common;

public record QuotaDecision(
        boolean allowed,
        String reason
) {
    public static QuotaDecision allow() {
        return new QuotaDecision(true, "ok");
    }
}

