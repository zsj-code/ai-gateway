package com.ai.gateway.infrastructure.config;

import com.ai.gateway.domain.port.AppRepository;
import com.ai.gateway.domain.port.AuditRecordRepository;
import com.ai.gateway.domain.port.ModelDefinitionRepository;
import com.ai.gateway.domain.port.ModelProviderRepository;
import com.ai.gateway.domain.port.PromptTemplateRepository;
import com.ai.gateway.domain.port.RoutePolicyRepository;
import com.ai.gateway.domain.port.TenantRepository;
import com.ai.gateway.domain.port.UsageRecordRepository;
import com.ai.gateway.infrastructure.memory.InMemoryAppRepository;
import com.ai.gateway.infrastructure.memory.InMemoryAuditRecordRepository;
import com.ai.gateway.infrastructure.memory.InMemoryModelDefinitionRepository;
import com.ai.gateway.infrastructure.memory.InMemoryModelProviderRepository;
import com.ai.gateway.infrastructure.memory.InMemoryPromptTemplateRepository;
import com.ai.gateway.infrastructure.memory.InMemoryRoutePolicyRepository;
import com.ai.gateway.infrastructure.memory.InMemoryTenantRepository;
import com.ai.gateway.infrastructure.memory.InMemoryUsageRecordRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "ai.gateway.persistence", name = "mode", havingValue = "mock", matchIfMissing = true)
public class InfrastructureConfig {
    @Bean
    public TenantRepository tenantRepository() {
        return new InMemoryTenantRepository();
    }

    @Bean
    public AppRepository appRepository() {
        return new InMemoryAppRepository();
    }

    @Bean
    public ModelProviderRepository modelProviderRepository() {
        return new InMemoryModelProviderRepository();
    }

    @Bean
    public ModelDefinitionRepository modelDefinitionRepository() {
        return new InMemoryModelDefinitionRepository();
    }

    @Bean
    public RoutePolicyRepository routePolicyRepository() {
        return new InMemoryRoutePolicyRepository();
    }

    @Bean
    public PromptTemplateRepository promptTemplateRepository() {
        return new InMemoryPromptTemplateRepository();
    }

    @Bean
    public UsageRecordRepository usageRecordRepository() {
        return new InMemoryUsageRecordRepository();
    }

    @Bean
    public AuditRecordRepository auditRecordRepository() {
        return new InMemoryAuditRecordRepository();
    }
}
