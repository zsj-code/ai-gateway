package com.ai.gateway.domain.service;

import com.ai.gateway.common.SafetyCheckResult;
import com.ai.gateway.common.SafetyContext;

public interface SafetyDomainService {
    SafetyCheckResult evaluateInput(String input, SafetyContext context);

    SafetyCheckResult evaluateOutput(String output, SafetyContext context);
}

