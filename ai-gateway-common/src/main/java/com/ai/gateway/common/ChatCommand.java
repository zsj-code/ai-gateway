package com.ai.gateway.common;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ChatCommand(
        Long tenantId,
        Long appId,
        String userId,
        String scene,
        String modelCode,
        String systemPrompt,
        String userPrompt,
        List<ChatMessage> messages,
        Map<String, Object> variables,
        boolean stream,
        String traceId,
        BigDecimal maxCost,
        Integer maxLatencyMs
) {
}

