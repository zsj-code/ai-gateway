package com.ai.gateway.domain.service;

import com.ai.gateway.common.PromptRenderContext;
import com.ai.gateway.common.RenderedPrompt;

public interface PromptRenderDomainService {
    RenderedPrompt render(PromptRenderContext context);
}

