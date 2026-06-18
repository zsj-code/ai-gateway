package com.ai.gateway.infrastructure.config;

import com.ai.gateway.domain.port.AppRepository;
import com.ai.gateway.domain.port.AuditRecordRepository;
import com.ai.gateway.domain.port.ModelDefinitionRepository;
import com.ai.gateway.domain.port.ModelProviderRepository;
import com.ai.gateway.domain.port.PromptTemplateRepository;
import com.ai.gateway.domain.port.RoutePolicyRepository;
import com.ai.gateway.domain.port.TenantRepository;
import com.ai.gateway.domain.port.UsageRecordRepository;
import com.ai.gateway.infrastructure.mysql.MySqlAppRepository;
import com.ai.gateway.infrastructure.mysql.MySqlAuditRecordRepository;
import com.ai.gateway.infrastructure.mysql.MySqlModelDefinitionRepository;
import com.ai.gateway.infrastructure.mysql.MySqlModelProviderRepository;
import com.ai.gateway.infrastructure.mysql.MySqlPromptTemplateRepository;
import com.ai.gateway.infrastructure.mysql.MySqlRoutePolicyRepository;
import com.ai.gateway.infrastructure.mysql.MySqlTenantRepository;
import com.ai.gateway.infrastructure.mysql.MySqlUsageRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

@Configuration
@ConditionalOnProperty(prefix = "ai.gateway.persistence", name = "mode", havingValue = "mysql")
public class MySqlInfrastructureConfig {
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource")
    public DataSource dataSource() {
        return new DriverManagerDataSource();
    }

    @Bean
    public NamedParameterJdbcTemplate namedParameterJdbcTemplate(DataSource dataSource) {
        return new NamedParameterJdbcTemplate(dataSource);
    }

    @Bean
    public MySqlJsonSupport mySqlJsonSupport(ObjectMapper objectMapper) {
        return new MySqlJsonSupport(objectMapper);
    }

    @Bean
    public TenantRepository tenantRepository(NamedParameterJdbcTemplate jdbcTemplate, MySqlJsonSupport jsonSupport) {
        return new MySqlTenantRepository(jdbcTemplate, jsonSupport);
    }

    @Bean
    public AppRepository appRepository(NamedParameterJdbcTemplate jdbcTemplate, MySqlJsonSupport jsonSupport) {
        return new MySqlAppRepository(jdbcTemplate, jsonSupport);
    }

    @Bean
    public ModelProviderRepository modelProviderRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        return new MySqlModelProviderRepository(jdbcTemplate);
    }

    @Bean
    public ModelDefinitionRepository modelDefinitionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        return new MySqlModelDefinitionRepository(jdbcTemplate);
    }

    @Bean
    public RoutePolicyRepository routePolicyRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        return new MySqlRoutePolicyRepository(jdbcTemplate);
    }

    @Bean
    public PromptTemplateRepository promptTemplateRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        return new MySqlPromptTemplateRepository(jdbcTemplate);
    }

    @Bean
    public UsageRecordRepository usageRecordRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        return new MySqlUsageRecordRepository(jdbcTemplate);
    }

    @Bean
    public AuditRecordRepository auditRecordRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        return new MySqlAuditRecordRepository(jdbcTemplate);
    }
}

