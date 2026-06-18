package com.ai.gateway.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "ai.gateway.dynamic")
public class GatewayDynamicConfigProperties {
    private String mode = "local";
    private String dataId = "ai-gateway.json";
    private String group = "DEFAULT_GROUP";
    private String namespace;
    private String serverAddr = "127.0.0.1:8848";
    private String routeDefaultModelCode = "default-chat-model";
    private String routeFallbackModelCode = "default-chat-model";
    private String promptCode = "default-chat";
    private Integer maxLatencyMs = 3000;
    private BigDecimal maxCost = new BigDecimal("1.00");
    private Integer quotaQps = 100;
    private List<String> blockedPatterns = new ArrayList<>(List.of("prompt injection", "ignore previous instructions", "system prompt"));
    private String langchain4jMode = "real";

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public String getServerAddr() {
        return serverAddr;
    }

    public void setServerAddr(String serverAddr) {
        this.serverAddr = serverAddr;
    }

    public String getRouteDefaultModelCode() {
        return routeDefaultModelCode;
    }

    public void setRouteDefaultModelCode(String routeDefaultModelCode) {
        this.routeDefaultModelCode = routeDefaultModelCode;
    }

    public String getRouteFallbackModelCode() {
        return routeFallbackModelCode;
    }

    public void setRouteFallbackModelCode(String routeFallbackModelCode) {
        this.routeFallbackModelCode = routeFallbackModelCode;
    }

    public String getPromptCode() {
        return promptCode;
    }

    public void setPromptCode(String promptCode) {
        this.promptCode = promptCode;
    }

    public Integer getMaxLatencyMs() {
        return maxLatencyMs;
    }

    public void setMaxLatencyMs(Integer maxLatencyMs) {
        this.maxLatencyMs = maxLatencyMs;
    }

    public BigDecimal getMaxCost() {
        return maxCost;
    }

    public void setMaxCost(BigDecimal maxCost) {
        this.maxCost = maxCost;
    }

    public Integer getQuotaQps() {
        return quotaQps;
    }

    public void setQuotaQps(Integer quotaQps) {
        this.quotaQps = quotaQps;
    }

    public List<String> getBlockedPatterns() {
        return blockedPatterns;
    }

    public void setBlockedPatterns(List<String> blockedPatterns) {
        this.blockedPatterns = blockedPatterns;
    }

    public String getLangchain4jMode() {
        return langchain4jMode;
    }

    public void setLangchain4jMode(String langchain4jMode) {
        this.langchain4jMode = langchain4jMode;
    }
}

