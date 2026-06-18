package com.ai.gateway.api.controller;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.GatewayDynamicConfigService;
import com.ai.gateway.common.GatewayDynamicSnapshot;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/v1/dynamic-config")
public class DynamicConfigController {
    private final GatewayDynamicConfigService gatewayDynamicConfigService;

    public DynamicConfigController(GatewayDynamicConfigService gatewayDynamicConfigService) {
        this.gatewayDynamicConfigService = gatewayDynamicConfigService;
    }

    @GetMapping
    public Mono<ApiResponse<GatewayDynamicSnapshot>> current() {
        return Mono.just(ApiResponse.success(gatewayDynamicConfigService.current()));
    }
}
