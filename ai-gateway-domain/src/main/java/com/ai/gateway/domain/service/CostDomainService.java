package com.ai.gateway.domain.service;

import java.math.BigDecimal;

public interface CostDomainService {
    BigDecimal calculateCost(long promptTokens, long completionTokens);
}

