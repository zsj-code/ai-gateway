package com.ai.gateway.application.support;

import com.ai.gateway.common.RouteContext;
import com.ai.gateway.common.RoutedModel;
import com.ai.gateway.common.GatewayDynamicConfigService;
import com.ai.gateway.common.GatewayDynamicSnapshot;
import com.ai.gateway.domain.model.ModelDefinition;
import com.ai.gateway.domain.port.ModelDefinitionRepository;
import com.ai.gateway.domain.service.ModelRouteDomainService;
import org.springframework.stereotype.Service;

@Service
public class DefaultModelRouteDomainService implements ModelRouteDomainService {
    private final ModelDefinitionRepository modelDefinitionRepository;
    private final GatewayDynamicConfigService gatewayDynamicConfigService;

    public DefaultModelRouteDomainService(ModelDefinitionRepository modelDefinitionRepository,
                                          GatewayDynamicConfigService gatewayDynamicConfigService) {
        this.modelDefinitionRepository = modelDefinitionRepository;
        this.gatewayDynamicConfigService = gatewayDynamicConfigService;
    }

    @Override
    public RoutedModel chooseModel(RouteContext context) {
        GatewayDynamicSnapshot snapshot = gatewayDynamicConfigService.current();
        String preferredModelCode = context.preferredModelCode() != null && !context.preferredModelCode().isBlank()
                ? context.preferredModelCode()
                : snapshot.routeDefaultModelCode();
        ModelDefinition model = modelDefinitionRepository.findByCode(preferredModelCode)
                .orElseGet(() -> modelDefinitionRepository.findAvailableByScene(context.scene()).stream().findFirst()
                        .orElseThrow(() -> new IllegalStateException("no available model")));
        return new RoutedModel("default-provider", model.modelCode(), model.modelName(), model.supportsStreaming(), model.supportsTools());
    }

    @Override
    public RoutedModel fallback(RouteContext context, Throwable cause) {
        GatewayDynamicSnapshot snapshot = gatewayDynamicConfigService.current();
        String fallbackModelCode = snapshot.routeFallbackModelCode();
        ModelDefinition model = modelDefinitionRepository.findByCode(fallbackModelCode)
                .orElseGet(() -> modelDefinitionRepository.findAvailableByScene(context.scene()).stream().findFirst()
                        .orElseThrow(() -> new IllegalStateException("no available fallback model")));
        return new RoutedModel("default-provider", model.modelCode(), model.modelName(), model.supportsStreaming(), model.supportsTools());
    }
}
