package com.ai.gateway.worker.consumer;

import com.ai.gateway.common.GatewayUsageEvent;
import com.ai.gateway.domain.model.UsageRecord;
import com.ai.gateway.domain.port.UsageRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
@RocketMQMessageListener(
        topic = "${ai.gateway.mq.usage-topic}",
        consumerGroup = "${ai.gateway.mq.consumer-group}.usage"
)
public class UsageEventConsumer implements RocketMQListener<String> {
    private final UsageRecordRepository usageRecordRepository;
    private final ObjectMapper objectMapper;

    public UsageEventConsumer(UsageRecordRepository usageRecordRepository, ObjectMapper objectMapper) {
        this.usageRecordRepository = usageRecordRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void onMessage(String message) {
        try {
            GatewayUsageEvent event = objectMapper.readValue(message, GatewayUsageEvent.class);
            UsageRecord current = usageRecordRepository.findByStatDate(event.tenantId(), event.appId(), event.modelCode(), event.statDate())
                    .orElse(new UsageRecord(null, event.tenantId(), event.appId(), event.modelCode(), event.statDate(), 0, 0, 0, 0, BigDecimal.ZERO, LocalDateTime.now(), LocalDateTime.now()));
            UsageRecord next = new UsageRecord(
                    current.id(),
                    current.tenantId(),
                    current.appId(),
                    current.modelCode(),
                    current.statDate(),
                    current.requestCount() + event.requestCount(),
                    current.promptTokens() + event.promptTokens(),
                    current.completionTokens() + event.completionTokens(),
                    current.totalTokens() + event.totalTokens(),
                    current.totalCost().add(event.totalCost()),
                    current.createdAt(),
                    LocalDateTime.now()
            );
            usageRecordRepository.upsertDailyUsage(next);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to consume usage event", ex);
        }
    }
}

