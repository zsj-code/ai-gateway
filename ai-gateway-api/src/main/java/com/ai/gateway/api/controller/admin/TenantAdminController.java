package com.ai.gateway.api.controller.admin;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.common.GatewayException;
import com.ai.gateway.domain.model.Tenant;
import com.ai.gateway.domain.port.TenantRepository;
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
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/admin/tenants")
public class TenantAdminController {
    private final TenantRepository tenantRepository;

    public TenantAdminController(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @GetMapping
    public Mono<ApiResponse<List<Tenant>>> list() {
        return Mono.fromCallable(() -> ApiResponse.success(tenantRepository.findAll()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/{id}")
    public Mono<ApiResponse<Tenant>> detail(@PathVariable Long id) {
        return Mono.fromCallable(() -> tenantRepository.findById(id)
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "tenant not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping
    public Mono<ApiResponse<Tenant>> create(@Valid @RequestBody TenantRequest request) {
        return Mono.fromCallable(() -> {
            LocalDateTime now = LocalDateTime.now();
            Tenant tenant = new Tenant(
                    request.id,
                    request.tenantCode,
                    request.tenantName,
                    request.status == null ? 1 : request.status,
                    request.dailyBudget == null ? BigDecimal.ZERO : request.dailyBudget,
                    request.monthlyBudget == null ? BigDecimal.ZERO : request.monthlyBudget,
                    now,
                    now
            );
            return ApiResponse.success(tenantRepository.save(tenant));
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @PutMapping("/{id}")
    public Mono<ApiResponse<Tenant>> update(@PathVariable Long id, @Valid @RequestBody TenantRequest request) {
        return Mono.fromCallable(() -> tenantRepository.findById(id)
                .map(existing -> {
                    Tenant tenant = new Tenant(
                            existing.id(),
                            request.tenantCode,
                            request.tenantName,
                            request.status == null ? existing.status() : request.status,
                            request.dailyBudget == null ? BigDecimal.ZERO : request.dailyBudget,
                            request.monthlyBudget == null ? BigDecimal.ZERO : request.monthlyBudget,
                            existing.createdAt(),
                            LocalDateTime.now()
                    );
                    return ApiResponse.success(tenantRepository.save(tenant));
                })
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "tenant not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @DeleteMapping("/{id}")
    public Mono<ApiResponse<Tenant>> disable(@PathVariable Long id) {
        return Mono.fromCallable(() -> tenantRepository.findById(id)
                .map(existing -> tenantRepository.save(new Tenant(
                        existing.id(),
                        existing.tenantCode(),
                        existing.tenantName(),
                        0,
                        existing.dailyBudget(),
                        existing.monthlyBudget(),
                        existing.createdAt(),
                        LocalDateTime.now()
                )))
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "tenant not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public record TenantRequest(
            Long id,
            @NotBlank String tenantCode,
            @NotBlank String tenantName,
            Integer status,
            BigDecimal dailyBudget,
            BigDecimal monthlyBudget
    ) {
    }
}
