package com.ai.gateway.common;

import java.util.List;
import java.util.Map;

public record PromptRenderContext(
        String promptCode,
        String templateContent,
        List<ChatMessage> messages,
        Map<String, Object> variables
) {
}

