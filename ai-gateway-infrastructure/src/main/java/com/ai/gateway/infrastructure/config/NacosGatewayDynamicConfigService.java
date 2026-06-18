package com.ai.gateway.infrastructure.config;

import com.ai.gateway.common.GatewayDynamicConfigService;
import com.ai.gateway.common.GatewayDynamicSnapshot;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.config.listener.Listener;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

class NacosGatewayDynamicConfigService implements GatewayDynamicConfigService {
    private final ConfigService configService;
    private final GatewayDynamicConfigProperties properties;
    private final ObjectMapper objectMapper;
    private final AtomicReference<GatewayDynamicSnapshot> snapshotRef = new AtomicReference<>();
    private final Executor executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "nacos-dynamic-config-listener");
        thread.setDaemon(true);
        return thread;
    });

    public NacosGatewayDynamicConfigService(ConfigService configService,
                                            GatewayDynamicConfigProperties properties,
                                            ObjectMapper objectMapper) {
        this.configService = configService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        reload();
        try {
            configService.addListener(properties.getDataId(), properties.getGroup(), new Listener() {
                @Override
                public Executor getExecutor() {
                    return executor;
                }

                @Override
                public void receiveConfigInfo(String configInfo) {
                    snapshotRef.set(parse(configInfo));
                }
            });
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to subscribe Nacos dynamic config", ex);
        }
    }

    @Override
    public GatewayDynamicSnapshot current() {
        GatewayDynamicSnapshot snapshot = snapshotRef.get();
        return snapshot != null ? snapshot : fallbackSnapshot();
    }

    private void reload() {
        try {
            String config = configService.getConfig(properties.getDataId(), properties.getGroup(), 3000);
            if (config == null || config.isBlank()) {
                snapshotRef.set(fallbackSnapshot());
            } else {
                snapshotRef.set(parse(config));
            }
        } catch (Exception ex) {
            snapshotRef.set(fallbackSnapshot());
        }
    }

    private GatewayDynamicSnapshot parse(String configInfo) {
        try {
            JsonNode root = objectMapper.readTree(new StringReader(configInfo));
            List<String> blockedPatterns = new ArrayList<>();
            JsonNode patterns = root.path("blockedPatterns");
            if (patterns.isArray()) {
                for (JsonNode node : patterns) {
                    blockedPatterns.add(node.asText());
                }
            }
            return new GatewayDynamicSnapshot(
                    text(root, "routeDefaultModelCode", properties.getRouteDefaultModelCode()),
                    text(root, "routeFallbackModelCode", properties.getRouteFallbackModelCode()),
                    text(root, "promptCode", properties.getPromptCode()),
                    integer(root, "maxLatencyMs", properties.getMaxLatencyMs()),
                    decimal(root, "maxCost", properties.getMaxCost()),
                    integer(root, "quotaQps", properties.getQuotaQps()),
                    blockedPatterns.isEmpty() ? properties.getBlockedPatterns() : blockedPatterns,
                    text(root, "langchain4jMode", properties.getLangchain4jMode())
            );
        } catch (Exception ex) {
            return fallbackSnapshot();
        }
    }

    private GatewayDynamicSnapshot fallbackSnapshot() {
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

    private String text(JsonNode root, String field, String defaultValue) {
        JsonNode node = root.path(field);
        return node.isMissingNode() || node.isNull() || node.asText().isBlank() ? defaultValue : node.asText();
    }

    private Integer integer(JsonNode root, String field, Integer defaultValue) {
        JsonNode node = root.path(field);
        return node.isMissingNode() || node.isNull() ? defaultValue : node.asInt();
    }

    private BigDecimal decimal(JsonNode root, String field, BigDecimal defaultValue) {
        JsonNode node = root.path(field);
        return node.isMissingNode() || node.isNull() ? defaultValue : node.decimalValue();
    }
}
