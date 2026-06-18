package com.ai.gateway.infrastructure.memory;

import com.ai.gateway.domain.model.App;
import com.ai.gateway.domain.port.AppRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryAppRepository implements AppRepository {
    private final ConcurrentHashMap<Long, App> data = new ConcurrentHashMap<>();

    @Override
    public Optional<App> findById(Long id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public Optional<App> findByAppCode(String appCode) {
        return data.values().stream().filter(app -> app.appCode().equals(appCode)).findFirst();
    }

    @Override
    public Optional<App> findByApiKeyHash(String apiKeyHash) {
        return data.values().stream().filter(app -> app.apiKeyHash().equals(apiKeyHash)).findFirst();
    }

    @Override
    public List<App> findByTenantId(Long tenantId) {
        return data.values().stream().filter(app -> app.tenantId().equals(tenantId)).toList();
    }

    @Override
    public App save(App app) {
        data.put(app.id(), app);
        return app;
    }
}

