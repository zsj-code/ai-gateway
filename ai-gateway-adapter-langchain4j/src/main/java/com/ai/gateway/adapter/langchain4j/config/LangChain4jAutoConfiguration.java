package com.ai.gateway.adapter.langchain4j.config;

import com.ai.gateway.common.ModelClient;
import com.ai.gateway.common.StreamCancellationRegistry;
import com.ai.gateway.adapter.langchain4j.real.OpenAiLangChain4jModelClient;
import com.ai.gateway.domain.port.ModelProviderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(LangChain4jProperties.class)
public class LangChain4jAutoConfiguration {
    @Bean
    public ModelClient realModelClient(LangChain4jProperties properties,
                                       ModelProviderRepository modelProviderRepository,
                                       ObjectMapper objectMapper,
                                       StreamCancellationRegistry streamCancellationRegistry) {
        return new OpenAiLangChain4jModelClient(properties, modelProviderRepository, objectMapper, streamCancellationRegistry);
    }
}

