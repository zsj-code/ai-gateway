package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.ModelDefinition;

import java.util.List;
import java.util.Optional;

public interface ModelDefinitionRepository {
    Optional<ModelDefinition> findById(Long id);

    Optional<ModelDefinition> findByCode(String modelCode);

    List<ModelDefinition> findAll();

    List<ModelDefinition> findEnabledByProviderCode(String providerCode);

    List<ModelDefinition> findAvailableByScene(String scene);

    ModelDefinition save(ModelDefinition modelDefinition);
}

