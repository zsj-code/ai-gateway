package com.ai.gateway.api.controller;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.domain.model.ModelDefinition;
import com.ai.gateway.domain.port.ModelDefinitionRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

@RestController
@RequestMapping("/v1/models")
public class ModelController {
    private final ModelDefinitionRepository modelDefinitionRepository;

    public ModelController(ModelDefinitionRepository modelDefinitionRepository) {
        this.modelDefinitionRepository = modelDefinitionRepository;
    }

    @GetMapping
    public Mono<ApiResponse<List<ModelDefinition>>> list() {
        return Mono.fromCallable(() -> ApiResponse.success(modelDefinitionRepository.findAvailableByScene("chat")))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/{modelCode}")
    public Mono<ApiResponse<ModelDefinition>> detail(@PathVariable String modelCode) {
        return Mono.fromCallable(() -> modelDefinitionRepository.findByCode(modelCode)
                .map(ApiResponse::success)
                .orElseGet(() -> ApiResponse.fail(com.ai.gateway.common.ErrorCode.NOT_FOUND)))
                .subscribeOn(Schedulers.boundedElastic());
    }
}
