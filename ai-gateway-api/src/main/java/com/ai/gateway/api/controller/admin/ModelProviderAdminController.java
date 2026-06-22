package com.ai.gateway.api.controller.admin;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.common.GatewayException;
import com.ai.gateway.domain.model.ModelProvider;
import com.ai.gateway.domain.port.ModelProviderRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/admin/model-providers")
public class ModelProviderAdminController {
    private final ModelProviderRepository repository;

    public ModelProviderAdminController(ModelProviderRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public Mono<ApiResponse<List<ModelProvider>>> list() {
        return Mono.fromCallable(() -> ApiResponse.success(repository.findAll()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/{id}")
    public Mono<ApiResponse<ModelProvider>> detail(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "model provider not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping
    public Mono<ApiResponse<ModelProvider>> create(@Valid @RequestBody ModelProviderRequest request) {
        return Mono.fromCallable(() -> {
            LocalDateTime now = LocalDateTime.now();
            ModelProvider provider = new ModelProvider(
                    request.id,
                    request.providerCode,
                    request.providerName,
                    request.providerType,
                    request.baseUrl,
                    request.authType,
                    request.authConfig,
                    request.status == null ? 1 : request.status,
                    now,
                    now
            );
            return ApiResponse.success(repository.save(provider));
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @PutMapping("/{id}")
    public Mono<ApiResponse<ModelProvider>> update(@PathVariable Long id, @Valid @RequestBody ModelProviderRequest request) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(existing -> {
                    ModelProvider provider = new ModelProvider(
                            existing.id(),
                            request.providerCode,
                            request.providerName,
                            request.providerType,
                            request.baseUrl,
                            request.authType,
                            request.authConfig,
                            request.status == null ? existing.status() : request.status,
                            existing.createdAt(),
                            LocalDateTime.now()
                    );
                    return ApiResponse.success(repository.save(provider));
                })
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "model provider not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @DeleteMapping("/{id}")
    public Mono<ApiResponse<ModelProvider>> disable(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(existing -> repository.save(new ModelProvider(
                        existing.id(),
                        existing.providerCode(),
                        existing.providerName(),
                        existing.providerType(),
                        existing.baseUrl(),
                        existing.authType(),
                        existing.authConfig(),
                        0,
                        existing.createdAt(),
                        LocalDateTime.now()
                )))
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "model provider not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public record ModelProviderRequest(
            Long id,
            @NotBlank String providerCode,
            @NotBlank String providerName,
            @NotBlank String providerType,
            @NotBlank String baseUrl,
            @NotBlank String authType,
            String authConfig,
            Integer status
    ) {
    }
}
