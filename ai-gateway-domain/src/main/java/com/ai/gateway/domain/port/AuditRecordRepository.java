package com.ai.gateway.domain.port;

import com.ai.gateway.domain.model.AuditRecord;

import java.util.List;

public interface AuditRecordRepository {
    AuditRecord save(AuditRecord auditRecord);

    List<AuditRecord> findLatest(int limit);
}

