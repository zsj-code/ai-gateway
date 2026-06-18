package com.ai.gateway.infrastructure.config;

import com.ai.gateway.common.GatewayDynamicConfigService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.alibaba.nacos.api.config.ConfigService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(GatewayDynamicConfigProperties.class)
public class GatewayDynamicConfigAutoConfiguration {
    @Bean
    @ConditionalOnProperty(prefix = "ai.gateway.dynamic", name = "mode", havingValue = "local", matchIfMissing = true)
    public GatewayDynamicConfigService localGatewayDynamicConfigService(GatewayDynamicConfigProperties properties) {
        return new LocalGatewayDynamicConfigService(properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "ai.gateway.dynamic", name = "mode", havingValue = "nacos")
    @ConditionalOnMissingBean(GatewayDynamicConfigService.class)
    public GatewayDynamicConfigService nacosGatewayDynamicConfigService(ConfigService configService,
                                                                        GatewayDynamicConfigProperties properties,
                                                                        ObjectMapper objectMapper) {
        return new NacosGatewayDynamicConfigService(configService, properties, objectMapper);
    }
}
