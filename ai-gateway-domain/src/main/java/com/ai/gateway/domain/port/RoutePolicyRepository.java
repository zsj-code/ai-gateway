package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.RoutePolicy;

import java.util.List;
import java.util.Optional;

public interface RoutePolicyRepository {
    Optional<RoutePolicy> findActiveByTenantAndScene(Long tenantId, String scene);

    List<RoutePolicy> findByTenantId(Long tenantId);

    RoutePolicy save(RoutePolicy routePolicy);
}

