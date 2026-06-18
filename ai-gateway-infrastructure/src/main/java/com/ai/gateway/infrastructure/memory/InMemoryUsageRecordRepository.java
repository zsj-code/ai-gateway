package com.ai.gateway.infrastructure.memory;

import com.ai.gateway.domain.model.UsageRecord;
import com.ai.gateway.domain.port.UsageRecordRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryUsageRecordRepository implements UsageRecordRepository {
    private final ConcurrentHashMap<String, UsageRecord> data = new ConcurrentHashMap<>();

    @Override
    public UsageRecord upsertDailyUsage(UsageRecord usageRecord) {
        data.put(key(usageRecord.tenantId(), usageRecord.appId(), usageRecord.modelCode(), usageRecord.statDate()), usageRecord);
        return usageRecord;
    }

    @Override
    public Optional<UsageRecord> findByStatDate(Long tenantId, Long appId, String modelCode, LocalDate statDate) {
        return Optional.ofNullable(data.get(key(tenantId, appId, modelCode, statDate)));
    }

    private String key(Long tenantId, Long appId, String modelCode, LocalDate statDate) {
        return tenantId + ":" + appId + ":" + modelCode + ":" + statDate;
    }
}

