package com.ai.gateway.adapter.langchain4j.config;

import com.ai.gateway.common.ModelClient;
import com.ai.gateway.adapter.langchain4j.mock.MockLangChain4jModelClient;
import com.ai.gateway.adapter.langchain4j.real.OpenAiLangChain4jModelClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(LangChain4jProperties.class)
public class LangChain4jAutoConfiguration {
    @Bean
    @ConditionalOnProperty(prefix = "ai.gateway.langchain4j", name = "mode", havingValue = "real")
    public ModelClient realModelClient(LangChain4jProperties properties) {
        return new OpenAiLangChain4jModelClient(properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "ai.gateway.langchain4j", name = "mode", havingValue = "mock", matchIfMissing = true)
    public ModelClient mockModelClient() {
        return new MockLangChain4jModelClient();
    }
}

