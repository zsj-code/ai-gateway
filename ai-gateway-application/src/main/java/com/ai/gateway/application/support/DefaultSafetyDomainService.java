package com.ai.gateway.application.support;

import com.ai.gateway.common.SafetyCheckResult;
import com.ai.gateway.common.SafetyContext;
import com.ai.gateway.common.GatewayDynamicConfigService;
import com.ai.gateway.domain.service.SafetyDomainService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DefaultSafetyDomainService implements SafetyDomainService {
    private final GatewayDynamicConfigService gatewayDynamicConfigService;

    public DefaultSafetyDomainService(GatewayDynamicConfigService gatewayDynamicConfigService) {
        this.gatewayDynamicConfigService = gatewayDynamicConfigService;
    }

    @Override
    public SafetyCheckResult evaluateInput(String input, SafetyContext context) {
        if (input == null) {
            return SafetyCheckResult.pass();
        }
        String lower = input.toLowerCase();
        for (String blocked : gatewayDynamicConfigService.current().blockedPatterns()) {
            if (lower.contains(blocked)) {
                return new SafetyCheckResult(false, "BLOCK", "blocked pattern detected: " + blocked);
            }
        }
        return SafetyCheckResult.pass();
    }

    @Override
    public SafetyCheckResult evaluateOutput(String output, SafetyContext context) {
        return SafetyCheckResult.pass();
    }
}
