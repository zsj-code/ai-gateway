package com.ai.gateway.api.controller;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.domain.model.PromptTemplate;
import com.ai.gateway.domain.port.PromptTemplateRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

@RestController
@RequestMapping("/v1/prompts")
public class PromptController {
    private final PromptTemplateRepository promptTemplateRepository;

    public PromptController(PromptTemplateRepository promptTemplateRepository) {
        this.promptTemplateRepository = promptTemplateRepository;
    }

    @GetMapping
    public Mono<ApiResponse<List<PromptTemplate>>> list(@RequestParam(defaultValue = "1") Long tenantId,
                                                        @RequestParam(defaultValue = "default-chat") String promptCode) {
        return Mono.fromCallable(() -> ApiResponse.success(promptTemplateRepository.findVersions(tenantId, promptCode)))
                .subscribeOn(Schedulers.boundedElastic());
    }
}
