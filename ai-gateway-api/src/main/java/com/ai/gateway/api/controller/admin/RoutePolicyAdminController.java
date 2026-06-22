package com.ai.gateway.api.controller.admin;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.common.GatewayException;
import com.ai.gateway.domain.model.RoutePolicy;
import com.ai.gateway.domain.port.RoutePolicyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/admin/route-policies")
public class RoutePolicyAdminController {
    private static final Logger log = LoggerFactory.getLogger(RoutePolicyAdminController.class);
    private final RoutePolicyRepository repository;

    public RoutePolicyAdminController(RoutePolicyRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public Mono<ApiResponse<List<RoutePolicy>>> list(@RequestParam(name = "tenantId", required = false) String tenantId) {
        log.info("GET /admin/route-policies tenantId={}", tenantId);
        return Mono.fromCallable(() -> {
            Long parsedTenantId = parseTenantId(tenantId);
            return ApiResponse.success(parsedTenantId == null ? repository.findAll() : repository.findByTenantId(parsedTenantId));
        })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/{id}")
    public Mono<ApiResponse<RoutePolicy>> detail(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "route policy not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping
    public Mono<ApiResponse<RoutePolicy>> create(@Valid @RequestBody RoutePolicyRequest request) {
        return Mono.fromCallable(() -> {
            LocalDateTime now = LocalDateTime.now();
            RoutePolicy routePolicy = new RoutePolicy(
                    request.id,
                    request.tenantId,
                    request.policyCode,
                    request.policyName,
                    request.scene,
                    request.priority == null ? 0 : request.priority,
                    request.routeConfig,
                    request.fallbackConfig,
                    request.status == null ? 1 : request.status,
                    request.version == null ? 1 : request.version,
                    now,
                    now
            );
            return ApiResponse.success(repository.save(routePolicy));
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @PutMapping("/{id}")
    public Mono<ApiResponse<RoutePolicy>> update(@PathVariable Long id, @Valid @RequestBody RoutePolicyRequest request) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(existing -> {
                    RoutePolicy routePolicy = new RoutePolicy(
                            existing.id(),
                            request.tenantId,
                            request.policyCode,
                            request.policyName,
                            request.scene,
                            request.priority == null ? existing.priority() : request.priority,
                            request.routeConfig,
                            request.fallbackConfig,
                            request.status == null ? existing.status() : request.status,
                            request.version == null ? existing.version() : request.version,
                            existing.createdAt(),
                            LocalDateTime.now()
                    );
                    return ApiResponse.success(repository.save(routePolicy));
                })
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "route policy not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @DeleteMapping("/{id}")
    public Mono<ApiResponse<RoutePolicy>> disable(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(existing -> repository.save(new RoutePolicy(
                        existing.id(),
                        existing.tenantId(),
                        existing.policyCode(),
                        existing.policyName(),
                        existing.scene(),
                        existing.priority(),
                        existing.routeConfig(),
                        existing.fallbackConfig(),
                        0,
                        existing.version(),
                        existing.createdAt(),
                        LocalDateTime.now()
                )))
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "route policy not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public record RoutePolicyRequest(
            Long id,
            @NotNull Long tenantId,
            @NotBlank String policyCode,
            @NotBlank String policyName,
            @NotBlank String scene,
            Integer priority,
            @NotBlank String routeConfig,
            String fallbackConfig,
            Integer status,
            Integer version
    ) {
    }

    private Long parseTenantId(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(tenantId);
        } catch (NumberFormatException ex) {
            throw new GatewayException(ErrorCode.BAD_REQUEST, "tenantId must be a number");
        }
    }
}
