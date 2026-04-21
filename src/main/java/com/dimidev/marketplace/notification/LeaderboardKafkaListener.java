package com.dimidev.marketplace.notification;

import com.dimidev.marketplace.config.KafkaTopicsConfig;
import com.dimidev.marketplace.event.UserPointsAwardedEvent;
import com.dimidev.marketplace.service.leaderboard.LeaderboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class LeaderboardKafkaListener {

    private final ObjectMapper objectMapper;
    private final LeaderboardService leaderboardService;

    @KafkaListener(topics = KafkaTopicsConfig.USER_POINTS_EVENTS_TOPIC, groupId = "leaderboard-user-points-group")
    public void onUserPointsAwarded(String json) {
        UserPointsAwardedEvent event = read(json);
        leaderboardService.applyPoints(event);
        log.debug("leaderboard points applied: userId={} points={}",
                event.userId(), event.points());
    }

    private UserPointsAwardedEvent read(String json) {
        try {
            return objectMapper.readValue(json, UserPointsAwardedEvent.class);
        } catch (JacksonException e) {
            throw new IllegalStateException("Не удалось разобрать JSON события leaderboard", e);
        }
    }
}

