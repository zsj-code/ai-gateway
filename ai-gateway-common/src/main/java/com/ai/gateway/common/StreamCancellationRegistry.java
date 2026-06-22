package com.ai.gateway.common;

public interface StreamCancellationRegistry {
    void register(String traceId, Runnable cancellationAction);

    boolean cancel(String traceId);

    void clear(String traceId);
}
