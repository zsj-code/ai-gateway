package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.App;

import java.util.List;
import java.util.Optional;

public interface AppRepository {
    Optional<App> findById(Long id);

    Optional<App> findByAppCode(String appCode);

    Optional<App> findByApiKeyHash(String apiKeyHash);

    List<App> findAll();

    List<App> findByTenantId(Long tenantId);

    App save(App app);
}

