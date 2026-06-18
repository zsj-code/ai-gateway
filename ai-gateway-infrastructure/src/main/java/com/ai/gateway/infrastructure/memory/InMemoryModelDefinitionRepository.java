package com.ai.gateway.infrastructure.memory;

import com.ai.gateway.domain.model.ModelDefinition;
import com.ai.gateway.domain.port.ModelDefinitionRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryModelDefinitionRepository implements ModelDefinitionRepository {
    private final ConcurrentHashMap<String, ModelDefinition> data = new ConcurrentHashMap<>();

    public InMemoryModelDefinitionRepository() {
        save(new ModelDefinition(
                1L,
                1L,
                "mock-chat-model",
                "Mock Chat Model",
                "CHAT",
                8192,
                2048,
                true,
                true,
                false,
                new BigDecimal("0.00001"),
                new BigDecimal("0.00002"),
                1,
                LocalDateTime.now(),
                LocalDateTime.now()
        ));
        save(new ModelDefinition(
                2L,
                1L,
                "mock-embed-model",
                "Mock Embed Model",
                "EMBEDDING",
                8192,
                0,
                false,
                false,
                true,
                new BigDecimal("0.000005"),
                BigDecimal.ZERO,
                1,
                LocalDateTime.now(),
                LocalDateTime.now()
        ));
    }

    @Override
    public Optional<ModelDefinition> findByCode(String modelCode) {
        return Optional.ofNullable(data.get(modelCode));
    }

    @Override
    public List<ModelDefinition> findEnabledByProviderCode(String providerCode) {
        return data.values().stream().toList();
    }

    @Override
    public List<ModelDefinition> findAvailableByScene(String scene) {
        return data.values().stream()
                .filter(m -> m.status() == 1)
                .filter(m -> "CHAT".equals(m.modelType()))
                .toList();
    }

    @Override
    public ModelDefinition save(ModelDefinition modelDefinition) {
        data.put(modelDefinition.modelCode(), modelDefinition);
        return modelDefinition;
    }
}
