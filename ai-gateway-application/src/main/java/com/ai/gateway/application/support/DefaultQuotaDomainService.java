package com.ai.gateway.application.support;

import com.ai.gateway.common.QuotaContext;
import com.ai.gateway.common.QuotaDecision;
import com.ai.gateway.common.GatewayDynamicConfigService;
import com.ai.gateway.domain.service.QuotaDomainService;
import org.springframework.stereotype.Service;

@Service
public class DefaultQuotaDomainService implements QuotaDomainService {
    private final GatewayDynamicConfigService gatewayDynamicConfigService;

    public DefaultQuotaDomainService(GatewayDynamicConfigService gatewayDynamicConfigService) {
        this.gatewayDynamicConfigService = gatewayDynamicConfigService;
    }

    @Override
    public QuotaDecision check(QuotaContext context) {
        Integer quotaQps = gatewayDynamicConfigService.current().quotaQps();
        if (quotaQps != null && quotaQps > 0 && context.requestedAmount() > quotaQps) {
            return new QuotaDecision(false, "request exceeds dynamic quota");
        }
        return QuotaDecision.allow();
    }
}
