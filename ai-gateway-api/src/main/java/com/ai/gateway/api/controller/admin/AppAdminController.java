package com.ai.gateway.api.controller.admin;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.common.GatewayException;
import com.ai.gateway.domain.model.App;
import com.ai.gateway.domain.model.ModelDefinition;
import com.ai.gateway.domain.port.AppRepository;
import com.ai.gateway.domain.port.ModelDefinitionRepository;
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
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/apps")
public class AppAdminController {
    private final AppRepository repository;
    private final ModelDefinitionRepository modelRepository;

    public AppAdminController(AppRepository repository, ModelDefinitionRepository modelRepository) {
        this.repository = repository;
        this.modelRepository = modelRepository;
    }

    @GetMapping
    public Mono<ApiResponse<List<App>>> list(@RequestParam(name = "tenantId", required = false) Long tenantId) {
        return Mono.fromCallable(() -> ApiResponse.success(tenantId == null ? repository.findAll() : repository.findByTenantId(tenantId)))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/{id}")
    public Mono<ApiResponse<App>> detail(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "app not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/{id}/models")
    public Mono<ApiResponse<List<ModelDefinition>>> models(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(app -> ApiResponse.success(resolveAllowedModels(app)))
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "app not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping
    public Mono<ApiResponse<App>> create(@Valid @RequestBody AppRequest request) {
        return Mono.fromCallable(() -> {
            LocalDateTime now = LocalDateTime.now();
            App app = new App(
                    request.id,
                    request.tenantId,
                    request.appCode,
                    request.appName,
                    request.apiKeyHash,
                    request.apiSecretHash,
                    request.status == null ? 1 : request.status,
                    request.rateLimitQps == null ? 0 : request.rateLimitQps,
                    request.dailyQuota == null ? 0 : request.dailyQuota,
                    normalizeAllowedModels(request.allowedModels),
                    now,
                    now
            );
            return ApiResponse.success(repository.save(app));
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @PutMapping("/{id}")
    public Mono<ApiResponse<App>> update(@PathVariable Long id, @Valid @RequestBody AppRequest request) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(existing -> {
                    App app = new App(
                            existing.id(),
                            request.tenantId,
                            request.appCode,
                            request.appName,
                            request.apiKeyHash,
                            request.apiSecretHash,
                            request.status == null ? existing.status() : request.status,
                            request.rateLimitQps == null ? existing.rateLimitQps() : request.rateLimitQps,
                            request.dailyQuota == null ? existing.dailyQuota() : request.dailyQuota,
                            request.allowedModels == null ? existing.allowedModels() : normalizeAllowedModels(request.allowedModels),
                            existing.createdAt(),
                            LocalDateTime.now()
                    );
                    return ApiResponse.success(repository.save(app));
                })
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "app not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @DeleteMapping("/{id}")
    public Mono<ApiResponse<App>> disable(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(existing -> repository.save(new App(
                        existing.id(),
                        existing.tenantId(),
                        existing.appCode(),
                        existing.appName(),
                        existing.apiKeyHash(),
                        existing.apiSecretHash(),
                        0,
                        existing.rateLimitQps(),
                        existing.dailyQuota(),
                        existing.allowedModels(),
                        existing.createdAt(),
                        LocalDateTime.now()
                )))
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "app not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Set<String> normalizeAllowedModels(List<String> values) {
        return values == null ? Set.of() : new LinkedHashSet<>(values);
    }

    private List<ModelDefinition> resolveAllowedModels(App app) {
        Set<String> allowedModels = app.allowedModels();
        if (allowedModels == null || allowedModels.isEmpty()) {
            return List.of();
        }

        Map<String, ModelDefinition> modelMap = modelRepository.findAll().stream()
                .collect(Collectors.toMap(ModelDefinition::modelCode, Function.identity(), (left, right) -> left, java.util.LinkedHashMap::new));
        List<ModelDefinition> result = new ArrayList<>();
        for (String modelCode : allowedModels) {
            ModelDefinition modelDefinition = modelMap.get(modelCode);
            if (modelDefinition != null) {
                result.add(modelDefinition);
            }
        }
        return result;
    }

    public record AppRequest(
            Long id,
            @NotNull Long tenantId,
            @NotBlank String appCode,
            @NotBlank String appName,
            @NotBlank String apiKeyHash,
            String apiSecretHash,
            Integer status,
            Integer rateLimitQps,
            Integer dailyQuota,
            List<String> allowedModels
    ) {
    }
}
