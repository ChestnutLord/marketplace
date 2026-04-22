package com.dimidev.marketplace.service.recommendation;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RecommendationRedisProfileService {

    private static final Duration PROFILE_TTL = Duration.ofHours(4);

    private final StringRedisTemplate stringRedisTemplate;

    public void increment(Long userId, Long categoryId, PriceRange priceRange) {
        String categoryKey = categoriesKey(userId);
        String priceKey = priceRangesKey(userId);

        stringRedisTemplate.opsForZSet().incrementScore(categoryKey, String.valueOf(categoryId), 1d);
        stringRedisTemplate.opsForZSet().incrementScore(priceKey, priceRange.value(), 1d);
        stringRedisTemplate.expire(categoryKey, PROFILE_TTL);
        stringRedisTemplate.expire(priceKey, PROFILE_TTL);
    }

    public Map<Long, Long> getTopCategories(Long userId, int limit) {
        Set<ZSetOperations.TypedTuple<String>> tuples = stringRedisTemplate.opsForZSet()
                .reverseRangeWithScores(categoriesKey(userId), 0, limit - 1L);
        Map<Long, Long> result = new LinkedHashMap<>();
        if (tuples == null) {
            return result;
        }
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            if (tuple.getValue() == null || tuple.getScore() == null) {
                continue;
            }
            result.put(Long.parseLong(tuple.getValue()), tuple.getScore().longValue());
        }
        return result;
    }

    public Map<String, Long> getTopPriceRanges(Long userId, int limit) {
        Set<ZSetOperations.TypedTuple<String>> tuples = stringRedisTemplate.opsForZSet()
                .reverseRangeWithScores(priceRangesKey(userId), 0, limit - 1L);
        Map<String, Long> result = new LinkedHashMap<>();
        if (tuples == null) {
            return result;
        }
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            if (tuple.getValue() == null || tuple.getScore() == null) {
                continue;
            }
            result.put(tuple.getValue(), tuple.getScore().longValue());
        }
        return result;
    }

    public void restoreFromDb(Long userId, Map<String, Long> categories, Map<String, Long> priceRanges) {
        String categoryKey = categoriesKey(userId);
        String priceKey = priceRangesKey(userId);
        if (categories != null) {
            for (Map.Entry<String, Long> entry : categories.entrySet()) {
                stringRedisTemplate.opsForZSet().add(categoryKey, entry.getKey(), entry.getValue());
            }
        }
        if (priceRanges != null) {
            for (Map.Entry<String, Long> entry : priceRanges.entrySet()) {
                stringRedisTemplate.opsForZSet().add(priceKey, entry.getKey(), entry.getValue());
            }
        }
        stringRedisTemplate.expire(categoryKey, PROFILE_TTL);
        stringRedisTemplate.expire(priceKey, PROFILE_TTL);
    }

    private String categoriesKey(Long userId) {
        return "user:" + userId + ":categories";
    }

    private String priceRangesKey(Long userId) {
        return "user:" + userId + ":price_ranges";
    }
}
