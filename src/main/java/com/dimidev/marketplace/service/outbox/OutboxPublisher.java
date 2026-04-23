package com.dimidev.marketplace.service.outbox;

import com.dimidev.marketplace.config.KafkaTopicsConfig;
import com.dimidev.marketplace.model.outbox.OutboxEvent;
import com.dimidev.marketplace.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.dimidev.marketplace.time.TimeZones;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 8000)
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository.findAllNotSentForUpdate();
        if (events.isEmpty()) {
            return;
        }
        for (OutboxEvent event : events) {
            try {
                String topic = resolveTopic(event.getEventType());
                kafkaTemplate.send(topic, event.getAggregateId(), event.getPayload());
                event.setStatus("SENT");
                event.setProcessedAt(TimeZones.nowMoscowLocal());
            } catch (Exception ex) {
                log.error("outbox publish failed: outboxId={} eventType={} message={}",
                        event.getId(), event.getEventType(), ex.getMessage(), ex);
                event.setStatus("FAILED");
            }
        }
    }

    private String resolveTopic(String eventType) {
        return switch (eventType) {
            case "USER_CREATED" -> KafkaTopicsConfig.USER_EVENTS_TOPIC;
            case "COMMENT_REPLY_CREATED" -> KafkaTopicsConfig.COMMENT_EVENTS_TOPIC;
            case "AD_PRICE_CHANGED" -> KafkaTopicsConfig.AD_PRICE_EVENTS_TOPIC;
            case "AD_CATEGORY_CHANGED" -> KafkaTopicsConfig.AD_CATEGORY_EVENTS_TOPIC;
            case "USER_POINTS_AWARDED" -> KafkaTopicsConfig.USER_POINTS_EVENTS_TOPIC;
            default -> throw new IllegalArgumentException("Неизвестный тип outbox события: " + eventType);
        };
    }
}


