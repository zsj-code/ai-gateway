package com.ai.gateway.domain.service;

import com.ai.gateway.common.QuotaContext;
import com.ai.gateway.common.QuotaDecision;

public interface QuotaDomainService {
    QuotaDecision check(QuotaContext context);
}

