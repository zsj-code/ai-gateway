package com.ai.gateway.application.support;

import com.ai.gateway.domain.service.CostDomainService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class DefaultCostDomainService implements CostDomainService {
    @Override
    public BigDecimal calculateCost(long promptTokens, long completionTokens) {
        BigDecimal input = BigDecimal.valueOf(promptTokens).multiply(new BigDecimal("0.00001"));
        BigDecimal output = BigDecimal.valueOf(completionTokens).multiply(new BigDecimal("0.00002"));
        return input.add(output).setScale(6, RoundingMode.HALF_UP);
    }
}

