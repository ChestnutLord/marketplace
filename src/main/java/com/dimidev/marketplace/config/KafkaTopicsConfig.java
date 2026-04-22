package com.dimidev.marketplace.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.util.Map;

@Configuration
public class KafkaTopicsConfig {

    public static final String USER_EVENTS_TOPIC = "user-events";
    public static final String COMMENT_EVENTS_TOPIC = "comment-events";
    public static final String AD_PRICE_EVENTS_TOPIC = "ad-price-events";
    public static final String AD_CATEGORY_EVENTS_TOPIC = "ad-category-events";
    public static final String USER_POINTS_EVENTS_TOPIC = "user-points-events";
    public static final String AD_VIEW_EVENTS_TOPIC = "ad-view-events";

    @Bean
    public NewTopic userEventsTopic() {
        return TopicBuilder.name(USER_EVENTS_TOPIC)
                .partitions(3)
                .replicas(3)
                .configs(Map.of("min.insync.replicas", "2"))
                .build();
    }

    @Bean
    public NewTopic commentEventsTopic() {
        return TopicBuilder.name(COMMENT_EVENTS_TOPIC)
                .partitions(3)
                .replicas(3)
                .configs(Map.of("min.insync.replicas", "2"))
                .build();
    }

    @Bean
    public NewTopic adPriceEventsTopic() {
        return TopicBuilder.name(AD_PRICE_EVENTS_TOPIC)
                .partitions(3)
                .replicas(3)
                .configs(Map.of("min.insync.replicas", "2"))
                .build();
    }

    @Bean
    public NewTopic adCategoryEventsTopic() {
        return TopicBuilder.name(AD_CATEGORY_EVENTS_TOPIC)
                .partitions(3)
                .replicas(3)
                .configs(Map.of("min.insync.replicas", "2"))
                .build();
    }

    @Bean
    public NewTopic userPointsEventsTopic() {
        return TopicBuilder.name(USER_POINTS_EVENTS_TOPIC)
                .partitions(3)
                .replicas(3)
                .configs(Map.of("min.insync.replicas", "2"))
                .build();
    }

    @Bean
    public NewTopic adViewEventsTopic() {
        return TopicBuilder.name(AD_VIEW_EVENTS_TOPIC)
                .partitions(3)
                .replicas(3)
                .configs(Map.of("min.insync.replicas", "2"))
                .build();
    }
}
