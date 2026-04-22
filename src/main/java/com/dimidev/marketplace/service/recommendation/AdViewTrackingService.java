package com.dimidev.marketplace.service.recommendation;

import com.dimidev.marketplace.config.KafkaTopicsConfig;
import com.dimidev.marketplace.event.AdViewEvent;
import com.dimidev.marketplace.model.ad.Ad;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdViewTrackingService {

    private final RecommendationRedisProfileService recommendationRedisProfileService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void trackAdView(Long userId, Ad ad) {
        PriceRange priceRange = PriceRange.definePriceRangeByPrice(ad.getPrice());
        recommendationRedisProfileService.increment(userId, ad.getCategory().getId(), priceRange);

        AdViewEvent event = new AdViewEvent(
                userId,
                ad.getId(),
                ad.getCategory().getId(),
                ad.getPrice(),
                System.currentTimeMillis()
        );
        kafkaTemplate.send(KafkaTopicsConfig.AD_VIEW_EVENTS_TOPIC, String.valueOf(userId), write(event));
    }

    private String write(AdViewEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JacksonException e) {
            throw new IllegalStateException("Не удалось сериализовать событие просмотра объявления", e);
        }
    }
}
