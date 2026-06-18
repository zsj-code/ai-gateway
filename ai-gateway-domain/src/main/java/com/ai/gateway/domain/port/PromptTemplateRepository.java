package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.PromptTemplate;

import java.util.List;
import java.util.Optional;

public interface PromptTemplateRepository {
    Optional<PromptTemplate> findLatestByTenantAndCode(Long tenantId, String promptCode);

    List<PromptTemplate> findVersions(Long tenantId, String promptCode);

    PromptTemplate save(PromptTemplate promptTemplate);
}

