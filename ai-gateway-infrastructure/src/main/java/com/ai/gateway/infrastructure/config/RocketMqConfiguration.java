package com.ai.gateway.infrastructure.config;

import com.ai.gateway.application.support.AuditPublisher;
import com.ai.gateway.infrastructure.mq.RocketMqAuditPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(RocketMqProperties.class)
@ConditionalOnProperty(prefix = "ai.gateway.mq", name = "mode", havingValue = "rocketmq")
public class RocketMqConfiguration {
    @Bean
    public AuditPublisher auditPublisher(RocketMQTemplate rocketMQTemplate,
                                         RocketMqProperties properties,
                                         ObjectMapper objectMapper) {
        return new RocketMqAuditPublisher(rocketMQTemplate, properties, objectMapper);
    }
}
