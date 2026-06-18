package com.ai.gateway.infrastructure.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class ObjectMapperProvider {
    private final ObjectMapper objectMapper;

    public ObjectMapperProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize JSON", ex);
        }
    }

    public Set<String> toStringSet(String json) {
        try {
            if (json == null || json.isBlank()) {
                return Set.of();
            }
            List<String> list = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return new LinkedHashSet<>(list);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse JSON set", ex);
        }
    }
}
