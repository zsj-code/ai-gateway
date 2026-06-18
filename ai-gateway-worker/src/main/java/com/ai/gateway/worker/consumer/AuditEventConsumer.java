package com.ai.gateway.worker.consumer;

import com.ai.gateway.common.GatewayAuditEvent;
import com.ai.gateway.domain.model.AuditRecord;
import com.ai.gateway.domain.port.AuditRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = "${ai.gateway.mq.audit-topic}",
        consumerGroup = "${ai.gateway.mq.consumer-group}.audit"
)
public class AuditEventConsumer implements RocketMQListener<String> {
    private final AuditRecordRepository auditRecordRepository;
    private final ObjectMapper objectMapper;

    public AuditEventConsumer(AuditRecordRepository auditRecordRepository, ObjectMapper objectMapper) {
        this.auditRecordRepository = auditRecordRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onMessage(String message) {
        try {
            GatewayAuditEvent event = objectMapper.readValue(message, GatewayAuditEvent.class);
            auditRecordRepository.save(new AuditRecord(
                    null,
                    event.traceId(),
                    event.requestId(),
                    event.tenantId(),
                    event.appId(),
                    event.userId(),
                    event.scene(),
                    event.providerCode(),
                    event.modelCode(),
                    event.requestInput(),
                    event.requestOutput(),
                    event.promptTokens(),
                    event.completionTokens(),
                    event.totalTokens(),
                    event.cost(),
                    event.latencyMs(),
                    event.resultCode(),
                    event.resultMsg(),
                    event.safetyFlag(),
                    event.createdAt()
            ));
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to consume audit event", ex);
        }
    }
}

