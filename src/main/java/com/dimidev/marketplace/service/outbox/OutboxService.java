package com.dimidev.marketplace.service.outbox;

import com.dimidev.marketplace.model.outbox.OutboxEvent;
import com.dimidev.marketplace.repository.OutboxEventRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void saveEvent(String aggregateType,
                          String aggregateId,
                          String eventType,
                          Object payload) {
        OutboxEvent event = new OutboxEvent();
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        event.setPayload(toJson(payload));
        event.setStatus("NEW");
        outboxEventRepository.save(event);
        log.debug("outbox event saved: aggregateType={} aggregateId={} eventType={}",
                aggregateType, aggregateId, eventType);
    }

    private String toJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JacksonException e) {
            throw new IllegalStateException("Не удалось сериализовать событие outbox", e);
        }
    }
}



