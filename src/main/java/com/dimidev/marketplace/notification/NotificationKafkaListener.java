package com.dimidev.marketplace.notification;

import com.dimidev.marketplace.config.KafkaTopicsConfig;
import com.dimidev.marketplace.event.AdCategoryChangedEvent;
import com.dimidev.marketplace.event.AdPriceChangedEvent;
import com.dimidev.marketplace.event.CommentReplyCreatedEvent;
import com.dimidev.marketplace.event.UserCreatedEvent;
import com.dimidev.marketplace.service.notification.NotificationEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationKafkaListener {

    private final NotificationEmailService notificationEmailService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = KafkaTopicsConfig.USER_EVENTS_TOPIC, groupId = "notification-user-group")
    public void onUserEvent(String json) {
        UserCreatedEvent event = read(json, UserCreatedEvent.class);
        log.info("user event received: userId={} email={}", event.userId(), event.email());
        notificationEmailService.sendNotificationEmail("USER_CREATED", event);
    }

    @KafkaListener(topics = KafkaTopicsConfig.COMMENT_EVENTS_TOPIC, groupId = "notification-comment-group")
    public void onCommentEvent(String json) {
        CommentReplyCreatedEvent event = read(json, CommentReplyCreatedEvent.class);
        log.info("comment reply event received: commentId={} adId={} parentAuthorId={}",
                event.commentId(), event.adId(), event.parentAuthorId());
        notificationEmailService.sendNotificationEmail("COMMENT_REPLY_CREATED", event);
    }

    @KafkaListener(topics = KafkaTopicsConfig.AD_PRICE_EVENTS_TOPIC, groupId = "notification-ad-price-group")
    public void onAdPriceEvent(String json) {
        AdPriceChangedEvent event = read(json, AdPriceChangedEvent.class);
        log.info("ad price event received: adId={} oldPrice={} newPrice={}",
                event.adId(), event.oldPrice(), event.newPrice());
        notificationEmailService.sendNotificationEmail("AD_PRICE_CHANGED", event);
    }

    @KafkaListener(topics = KafkaTopicsConfig.AD_CATEGORY_EVENTS_TOPIC, groupId = "notification-ad-category-group")
    public void onAdCategoryEvent(String json) {
        AdCategoryChangedEvent event = read(json, AdCategoryChangedEvent.class);
        log.info("ad category event received: adId={} ownerId={} oldCategoryId={} newCategoryId={}",
                event.adId(), event.ownerId(), event.oldCategoryId(), event.newCategoryId());
        notificationEmailService.sendNotificationEmail("AD_CATEGORY_CHANGED", event);
    }

    private <T> T read(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (JacksonException e) {
            throw new IllegalStateException("Не удалось разобрать JSON события уведомления", e);
        }
    }
}


