package com.ai.gateway.infrastructure.memory;

import com.ai.gateway.domain.model.ModelProvider;
import com.ai.gateway.domain.port.ModelProviderRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryModelProviderRepository implements ModelProviderRepository {
    private final ConcurrentHashMap<String, ModelProvider> data = new ConcurrentHashMap<>();

    public InMemoryModelProviderRepository() {
        save(new ModelProvider(1L, "mock-provider", "Mock Provider", "MOCK", "http://localhost", "NONE", 1, LocalDateTime.now(), LocalDateTime.now()));
    }

    @Override
    public Optional<ModelProvider> findByCode(String providerCode) {
        return Optional.ofNullable(data.get(providerCode));
    }

    @Override
    public List<ModelProvider> findAllEnabled() {
        return data.values().stream().toList();
    }

    @Override
    public ModelProvider save(ModelProvider provider) {
        data.put(provider.providerCode(), provider);
        return provider;
    }
}

