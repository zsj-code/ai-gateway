package com.ai.gateway.common;

public record RoutedModel(
        String providerCode,
        String modelCode,
        String modelName,
        boolean streaming,
        boolean toolCalling
) {
}

