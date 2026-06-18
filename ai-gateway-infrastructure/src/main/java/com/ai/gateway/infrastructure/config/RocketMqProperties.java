package com.ai.gateway.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai.gateway.mq")
public class RocketMqProperties {
    private String mode = "local";
    private String auditTopic = "ai_gateway_audit_topic";
    private String usageTopic = "ai_gateway_usage_topic";
    private String consumerGroup = "ai_gateway_worker_group";

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getAuditTopic() {
        return auditTopic;
    }

    public void setAuditTopic(String auditTopic) {
        this.auditTopic = auditTopic;
    }

    public String getUsageTopic() {
        return usageTopic;
    }

    public void setUsageTopic(String usageTopic) {
        this.usageTopic = usageTopic;
    }

    public String getConsumerGroup() {
        return consumerGroup;
    }

    public void setConsumerGroup(String consumerGroup) {
        this.consumerGroup = consumerGroup;
    }
}
