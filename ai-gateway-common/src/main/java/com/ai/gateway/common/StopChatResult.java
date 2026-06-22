package com.ai.gateway.common;

public record StopChatResult(
        String traceId,
        boolean cancelled
) {
}
