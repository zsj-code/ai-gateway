package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.Tenant;

import java.util.List;
import java.util.Optional;

public interface TenantRepository {
    Optional<Tenant> findById(Long id);

    Optional<Tenant> findByCode(String tenantCode);

    List<Tenant> findAll();

    List<Tenant> findAllEnabled();

    Tenant save(Tenant tenant);
}

