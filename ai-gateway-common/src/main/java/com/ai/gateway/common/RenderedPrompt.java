package com.ai.gateway.common;

import java.util.List;

public record RenderedPrompt(
        String promptCode,
        String content,
        String systemPrompt,
        String userPrompt,
        List<ChatMessage> messages
) {
}

