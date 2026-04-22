package com.dimidev.marketplace.notification;

import com.dimidev.marketplace.config.KafkaTopicsConfig;
import com.dimidev.marketplace.event.AdViewEvent;
import com.dimidev.marketplace.service.recommendation.PriceRange;
import com.dimidev.marketplace.service.recommendation.UserStatsDelta;
import com.dimidev.marketplace.service.recommendation.UserViewStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class AdViewKafkaListener {

    private final ObjectMapper objectMapper;
    private final UserViewStatisticsService userViewStatisticsService;

    private final Map<Long, UserStatsDelta> buffer = new HashMap<>();

    @KafkaListener(topics = KafkaTopicsConfig.AD_VIEW_EVENTS_TOPIC, groupId = "ad-view-stats-group")
    public synchronized void onAdViewed(String json) {
        AdViewEvent event = read(json);
        Long userId = event.userId();
        UserStatsDelta delta = buffer.get(userId);
        if (delta == null) {
            delta = UserStatsDelta.empty();
        }

        String categoryKey = String.valueOf(event.categoryId());
        delta.categoryDeltas().merge(categoryKey, 1L, Long::sum);

        String priceRangeKey = PriceRange.definePriceRangeByPrice(event.price()).value();
        delta.priceDeltas().merge(priceRangeKey, 1L, Long::sum);

        buffer.put(userId, delta);
    }

    @Scheduled(fixedDelay = 8000)
    public synchronized void flush() {
        if (buffer.isEmpty()) {
            return;
        }
        Map<Long, UserStatsDelta> snapshot = new HashMap<>(buffer);
        buffer.clear();
        userViewStatisticsService.applyBatch(snapshot);
        log.debug("ad view stats flushed: users={}", snapshot.size());
    }

    private AdViewEvent read(String json) {
        try {
            return objectMapper.readValue(json, AdViewEvent.class);
        } catch (JacksonException e) {
            throw new IllegalStateException("Не удалось разобрать JSON события просмотра объявления", e);
        }
    }
}
