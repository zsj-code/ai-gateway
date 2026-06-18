package com.ai.gateway.common;

import java.util.List;

public record RenderedPrompt(
        String promptCode,
        String content,
        List<ChatMessage> messages
) {
}

