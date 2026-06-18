package com.ai.gateway.infrastructure.memory;

import com.ai.gateway.domain.model.Tenant;
import com.ai.gateway.domain.port.TenantRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTenantRepository implements TenantRepository {
    private final ConcurrentHashMap<Long, Tenant> data = new ConcurrentHashMap<>();

    public InMemoryTenantRepository() {
        save(new Tenant(1L, "default-tenant", "Default Tenant", 1, new BigDecimal("1000.00"), new BigDecimal("30000.00"), LocalDateTime.now(), LocalDateTime.now()));
    }

    @Override
    public Optional<Tenant> findById(Long id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public Optional<Tenant> findByCode(String tenantCode) {
        return data.values().stream().filter(t -> t.tenantCode().equals(tenantCode)).findFirst();
    }

    @Override
    public List<Tenant> findAllEnabled() {
        return data.values().stream().filter(t -> t.status() == 1).toList();
    }

    @Override
    public Tenant save(Tenant tenant) {
        data.put(tenant.id(), tenant);
        return tenant;
    }
}

