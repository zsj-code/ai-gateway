package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.ModelProvider;

import java.util.List;
import java.util.Optional;

public interface ModelProviderRepository {
    Optional<ModelProvider> findByCode(String providerCode);

    List<ModelProvider> findAllEnabled();

    ModelProvider save(ModelProvider provider);
}

