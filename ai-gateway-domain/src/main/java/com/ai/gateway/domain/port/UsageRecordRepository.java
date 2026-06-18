package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.UsageRecord;

import java.time.LocalDate;
import java.util.Optional;

public interface UsageRecordRepository {
    UsageRecord upsertDailyUsage(UsageRecord usageRecord);

    Optional<UsageRecord> findByStatDate(Long tenantId, Long appId, String modelCode, LocalDate statDate);
}

