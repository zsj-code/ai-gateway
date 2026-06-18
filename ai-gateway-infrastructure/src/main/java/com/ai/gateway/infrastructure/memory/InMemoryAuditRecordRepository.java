package com.ai.gateway.infrastructure.memory;

import com.ai.gateway.domain.model.AuditRecord;
import com.ai.gateway.domain.port.AuditRecordRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryAuditRecordRepository implements AuditRecordRepository {
    private final CopyOnWriteArrayList<AuditRecord> data = new CopyOnWriteArrayList<>();

    @Override
    public AuditRecord save(AuditRecord auditRecord) {
        data.add(auditRecord);
        return auditRecord;
    }

    @Override
    public List<AuditRecord> findLatest(int limit) {
        return data.stream()
                .sorted(Comparator.comparing(AuditRecord::createdAt).reversed())
                .limit(limit)
                .toList();
    }
}

