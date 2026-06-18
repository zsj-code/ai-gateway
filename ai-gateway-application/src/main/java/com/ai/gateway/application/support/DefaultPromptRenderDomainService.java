package com.ai.gateway.application.support;

import com.ai.gateway.common.ChatMessage;
import com.ai.gateway.common.PromptRenderContext;
import com.ai.gateway.common.RenderedPrompt;
import com.ai.gateway.domain.service.PromptRenderDomainService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class DefaultPromptRenderDomainService implements PromptRenderDomainService {
    @Override
    public RenderedPrompt render(PromptRenderContext context) {
        String content = replaceVariables(context.templateContent(), context.variables());
        return new RenderedPrompt(context.promptCode(), content, context.messages() == null ? List.of() : context.messages());
    }

    private String replaceVariables(String template, Map<String, Object> variables) {
        if (template == null) {
            return "";
        }
        String rendered = template;
        if (variables != null) {
            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                rendered = rendered.replace("{{" + entry.getKey() + "}}", String.valueOf(entry.getValue()));
            }
        }
        return rendered;
    }
}

