package com.ai.gateway.api.controller;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.domain.model.AuditRecord;
import com.ai.gateway.domain.port.AuditRecordRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;

@RestController
@RequestMapping("/v1/usage")
public class UsageController {
    private final AuditRecordRepository auditRecordRepository;

    public UsageController(AuditRecordRepository auditRecordRepository) {
        this.auditRecordRepository = auditRecordRepository;
    }

    @GetMapping("/statistics")
    public Mono<ApiResponse<List<AuditRecord>>> latest() {
        return Mono.fromCallable(() -> ApiResponse.success(auditRecordRepository.findLatest(20)))
                .subscribeOn(Schedulers.boundedElastic());
    }
}
