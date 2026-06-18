package com.ai.gateway.infrastructure.memory;

import com.ai.gateway.domain.model.RoutePolicy;
import com.ai.gateway.domain.port.RoutePolicyRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRoutePolicyRepository implements RoutePolicyRepository {
    private final ConcurrentHashMap<String, RoutePolicy> data = new ConcurrentHashMap<>();

    public InMemoryRoutePolicyRepository() {
        save(new RoutePolicy(1L, 1L, "default-chat-policy", "Default Chat Policy", "chat", 1, "{\"primary\":\"mock-chat-model\"}", "{\"fallback\":\"mock-chat-model\"}", 1, 1, LocalDateTime.now(), LocalDateTime.now()));
    }

    @Override
    public Optional<RoutePolicy> findActiveByTenantAndScene(Long tenantId, String scene) {
        return data.values().stream()
                .filter(policy -> policy.tenantId().equals(tenantId) && policy.scene().equalsIgnoreCase(scene) && policy.status() == 1)
                .max((a, b) -> Integer.compare(a.priority(), b.priority()));
    }

    @Override
    public List<RoutePolicy> findByTenantId(Long tenantId) {
        return data.values().stream().filter(policy -> policy.tenantId().equals(tenantId)).toList();
    }

    @Override
    public RoutePolicy save(RoutePolicy routePolicy) {
        data.put(routePolicy.policyCode(), routePolicy);
        return routePolicy;
    }
}
