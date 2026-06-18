package com.ai.gateway.infrastructure.config;

import com.ai.gateway.common.GatewayDynamicConfigService;
import com.ai.gateway.common.GatewayDynamicSnapshot;

class LocalGatewayDynamicConfigService implements GatewayDynamicConfigService {
    private final GatewayDynamicConfigProperties properties;

    public LocalGatewayDynamicConfigService(GatewayDynamicConfigProperties properties) {
        this.properties = properties;
    }

    @Override
    public GatewayDynamicSnapshot current() {
        return new GatewayDynamicSnapshot(
                properties.getRouteDefaultModelCode(),
                properties.getRouteFallbackModelCode(),
                properties.getPromptCode(),
                properties.getMaxLatencyMs(),
                properties.getMaxCost(),
                properties.getQuotaQps(),
                properties.getBlockedPatterns(),
                properties.getLangchain4jMode()
        );
    }
}
