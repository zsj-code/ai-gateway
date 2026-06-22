package com.ai.gateway.api.controller.admin;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.common.GatewayException;
import com.ai.gateway.domain.model.CurrencyCode;
import com.ai.gateway.domain.model.ModelDefinition;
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
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/admin/models")
public class ModelAdminController {
    private final ModelDefinitionRepository repository;

    public ModelAdminController(ModelDefinitionRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public Mono<ApiResponse<List<ModelDefinition>>> list() {
        return Mono.fromCallable(() -> ApiResponse.success(repository.findAll()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/{id}")
    public Mono<ApiResponse<ModelDefinition>> detail(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "model not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping
    public Mono<ApiResponse<ModelDefinition>> create(@Valid @RequestBody ModelRequest request) {
        return Mono.fromCallable(() -> {
            LocalDateTime now = LocalDateTime.now();
            String currencyCode = resolveCurrencyCode(request.currencyCode);
            ModelDefinition model = new ModelDefinition(
                    request.id,
                    request.providerId,
                    request.modelCode,
                    request.modelName,
                    request.modelType,
                    request.contextWindow == null ? 0 : request.contextWindow,
                    request.maxOutputTokens == null ? 0 : request.maxOutputTokens,
                    Boolean.TRUE.equals(request.supportsStreaming),
                    Boolean.TRUE.equals(request.supportsTools),
                    Boolean.TRUE.equals(request.supportsEmbeddings),
                    currencyCode,
                    CurrencyCode.fromCode(currencyCode).currencyName(),
                    request.inputTokenPrice == null ? BigDecimal.ZERO : request.inputTokenPrice,
                    request.outputTokenPrice == null ? BigDecimal.ZERO : request.outputTokenPrice,
                    request.status == null ? 1 : request.status,
                    now,
                    now
            );
            return ApiResponse.success(repository.save(model));
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @PutMapping("/{id}")
    public Mono<ApiResponse<ModelDefinition>> update(@PathVariable Long id, @Valid @RequestBody ModelRequest request) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(existing -> {
                    String currencyCode = resolveCurrencyCode(request.currencyCode, existing.currencyCode());
                    ModelDefinition model = new ModelDefinition(
                            existing.id(),
                            request.providerId,
                            request.modelCode,
                            request.modelName,
                            request.modelType,
                            request.contextWindow == null ? existing.contextWindow() : request.contextWindow,
                            request.maxOutputTokens == null ? existing.maxOutputTokens() : request.maxOutputTokens,
                            request.supportsStreaming == null ? existing.supportsStreaming() : request.supportsStreaming,
                            request.supportsTools == null ? existing.supportsTools() : request.supportsTools,
                            request.supportsEmbeddings == null ? existing.supportsEmbeddings() : request.supportsEmbeddings,
                            currencyCode,
                            CurrencyCode.fromCode(currencyCode).currencyName(),
                            request.inputTokenPrice == null ? existing.inputTokenPrice() : request.inputTokenPrice,
                            request.outputTokenPrice == null ? existing.outputTokenPrice() : request.outputTokenPrice,
                            request.status == null ? existing.status() : request.status,
                            existing.createdAt(),
                            LocalDateTime.now()
                    );
                    return ApiResponse.success(repository.save(model));
                })
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "model not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @DeleteMapping("/{id}")
    public Mono<ApiResponse<ModelDefinition>> disable(@PathVariable Long id) {
        return Mono.fromCallable(() -> repository.findById(id)
                .map(existing -> repository.save(new ModelDefinition(
                        existing.id(),
                        existing.providerId(),
                        existing.modelCode(),
                        existing.modelName(),
                        existing.modelType(),
                        existing.contextWindow(),
                        existing.maxOutputTokens(),
                        existing.supportsStreaming(),
                        existing.supportsTools(),
                        existing.supportsEmbeddings(),
                        existing.currencyCode(),
                        existing.currencyName(),
                        existing.inputTokenPrice(),
                        existing.outputTokenPrice(),
                        0,
                        existing.createdAt(),
                        LocalDateTime.now()
                )))
                .map(ApiResponse::success)
                .orElseThrow(() -> new GatewayException(ErrorCode.NOT_FOUND, "model not found")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public record ModelRequest(
            Long id,
            @NotNull Long providerId,
            @NotBlank String modelCode,
            @NotBlank String modelName,
            @NotBlank String modelType,
            Integer contextWindow,
            Integer maxOutputTokens,
            Boolean supportsStreaming,
            Boolean supportsTools,
            Boolean supportsEmbeddings,
            String currencyCode,
            BigDecimal inputTokenPrice,
            BigDecimal outputTokenPrice,
            Integer status
    ) {
    }

    private String resolveCurrencyCode(String currencyCode) {
        try {
            return CurrencyCode.normalizeCode(currencyCode);
        } catch (IllegalArgumentException ex) {
            throw new GatewayException(ErrorCode.BAD_REQUEST, ex.getMessage());
        }
    }

    private String resolveCurrencyCode(String currencyCode, String fallbackCurrencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return resolveCurrencyCode(fallbackCurrencyCode);
        }
        return resolveCurrencyCode(currencyCode);
    }
}
