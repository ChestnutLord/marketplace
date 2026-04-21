package com.dimidev.marketplace.service.leaderboard;

import com.dimidev.marketplace.dto.leaderboard.LeaderboardEntryDto;
import com.dimidev.marketplace.event.UserPointsAwardedEvent;
import com.dimidev.marketplace.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LeaderboardService {

    public static final String USER_LEADERBOARD_KEY = "leaderboard:users";
    private static final int TOP_USERS_LIMIT = 100;

    private final StringRedisTemplate stringRedisTemplate;

    public void applyPoints(UserPointsAwardedEvent event) {
        String member = String.valueOf(event.userId());
        stringRedisTemplate.opsForZSet().incrementScore(USER_LEADERBOARD_KEY, member, event.points());
    }

    public void resetDailyLeaderboard() {
        stringRedisTemplate.delete(USER_LEADERBOARD_KEY);
    }

    public List<LeaderboardEntryDto> getTopUsers() {
        Set<ZSetOperations.TypedTuple<String>> tuples = stringRedisTemplate.opsForZSet()
                .reverseRangeWithScores(USER_LEADERBOARD_KEY, 0, TOP_USERS_LIMIT - 1L);
        if (tuples == null || tuples.isEmpty()) {
            return List.of();
        }
        List<LeaderboardEntryDto> result = new ArrayList<>(tuples.size());
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            if (tuple.getValue() == null || tuple.getScore() == null) {
                continue;
            }
            result.add(new LeaderboardEntryDto(
                    Long.parseLong(tuple.getValue()),
                    tuple.getScore().longValue()
            ));
        }
        return result;
    }

    public LeaderboardEntryDto getUserRank(Long userId) {
        Double score = stringRedisTemplate.opsForZSet().score(USER_LEADERBOARD_KEY, String.valueOf(userId));
        if (score == null) {
            throw new NotFoundException("Пользователь с id= " + userId + " отсутствует в лидерборде");
        }
        return new LeaderboardEntryDto(userId, score.longValue());
    }
}


