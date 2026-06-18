package com.ai.gateway.common;

public record ChatChunk(
        String requestId,
        String traceId,
        String delta,
        boolean done
) {
}

