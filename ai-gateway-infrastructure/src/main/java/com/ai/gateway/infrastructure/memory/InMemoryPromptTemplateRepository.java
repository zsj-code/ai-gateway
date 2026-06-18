package com.ai.gateway.infrastructure.memory;

import com.ai.gateway.domain.model.PromptTemplate;
import com.ai.gateway.domain.port.PromptTemplateRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryPromptTemplateRepository implements PromptTemplateRepository {
    private final ConcurrentHashMap<String, PromptTemplate> data = new ConcurrentHashMap<>();

    public InMemoryPromptTemplateRepository() {
        save(new PromptTemplate(1L, 1L, "default-chat", "Default Chat Prompt", "system", "你是一个专业、谨慎、可靠的AI助手。", null, 1, 1, LocalDateTime.now(), LocalDateTime.now()));
    }

    @Override
    public Optional<PromptTemplate> findLatestByTenantAndCode(Long tenantId, String promptCode) {
        return data.values().stream()
                .filter(template -> template.tenantId().equals(tenantId) && template.promptCode().equals(promptCode))
                .max((a, b) -> Integer.compare(a.version(), b.version()));
    }

    @Override
    public List<PromptTemplate> findVersions(Long tenantId, String promptCode) {
        return data.values().stream().filter(v -> v.tenantId().equals(tenantId) && v.promptCode().equals(promptCode)).toList();
    }

    @Override
    public PromptTemplate save(PromptTemplate promptTemplate) {
        data.put(key(promptTemplate.tenantId(), promptTemplate.promptCode(), promptTemplate.version()), promptTemplate);
        return promptTemplate;
    }

    private String key(Long tenantId, String promptCode, int version) {
        return tenantId + ":" + promptCode + ":" + version;
    }
}
