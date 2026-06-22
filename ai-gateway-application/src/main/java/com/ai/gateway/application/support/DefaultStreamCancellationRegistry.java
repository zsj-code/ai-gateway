package com.ai.gateway.application.support;

import com.ai.gateway.common.StreamCancellationRegistry;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class DefaultStreamCancellationRegistry implements StreamCancellationRegistry {
    private final ConcurrentHashMap<String, Runnable> cancellationActions = new ConcurrentHashMap<>();

    @Override
    public void register(String traceId, Runnable cancellationAction) {
        if (traceId == null || traceId.isBlank() || cancellationAction == null) {
            return;
        }
        cancellationActions.put(traceId, cancellationAction);
    }

    @Override
    public boolean cancel(String traceId) {
        if (traceId == null || traceId.isBlank()) {
            return false;
        }
        Runnable action = cancellationActions.remove(traceId);
        if (action == null) {
            return false;
        }
        action.run();
        return true;
    }

    @Override
    public void clear(String traceId) {
        if (traceId != null && !traceId.isBlank()) {
            cancellationActions.remove(traceId);
        }
    }
}
