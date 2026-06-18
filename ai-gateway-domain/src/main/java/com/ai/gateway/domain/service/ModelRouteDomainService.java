package com.ai.gateway.domain.service;

import com.ai.gateway.common.RouteContext;
import com.ai.gateway.common.RoutedModel;

public interface ModelRouteDomainService {
    RoutedModel chooseModel(RouteContext context);

    RoutedModel fallback(RouteContext context, Throwable cause);
}

