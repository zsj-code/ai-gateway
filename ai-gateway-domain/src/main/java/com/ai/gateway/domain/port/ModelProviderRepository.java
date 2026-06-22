package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.ModelProvider;

import java.util.List;
import java.util.Optional;

public interface ModelProviderRepository {
    Optional<ModelProvider> findById(Long id);

    Optional<ModelProvider> findByCode(String providerCode);

    List<ModelProvider> findAll();

    List<ModelProvider> findAllEnabled();

    ModelProvider save(ModelProvider provider);
}

