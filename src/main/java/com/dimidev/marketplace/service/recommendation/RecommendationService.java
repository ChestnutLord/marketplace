package com.dimidev.marketplace.service.recommendation;

import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.recommendation.UserViewStatistics;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.service.ad.AdImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private static final int TOP_CATEGORIES_LIMIT = 3;
    private static final int TOP_PRICE_RANGES_LIMIT = 1;

    private final RecommendationRedisProfileService redisProfileService;
    private final UserViewStatisticsService userViewStatisticsService;
    private final AdRepository adRepository;
    private final AdImageService adImageService;

    public List<AdDto> getRecommendations(Long userId) {
        Map<Long, Long> categories = redisProfileService.getTopCategories(userId, TOP_CATEGORIES_LIMIT);
        Map<String, Long> priceRanges = redisProfileService.getTopPriceRanges(userId, TOP_PRICE_RANGES_LIMIT);

        if (categories.isEmpty() || priceRanges.isEmpty()) {
            restoreProfileFromDb(userId);
            categories = redisProfileService.getTopCategories(userId, TOP_CATEGORIES_LIMIT);
            priceRanges = redisProfileService.getTopPriceRanges(userId, TOP_PRICE_RANGES_LIMIT);
        }
        if (categories.isEmpty() || priceRanges.isEmpty()) {
            return List.of();
        }

        PriceRange topPriceRange = PriceRange.definePriceRangeByValue(
                priceRanges.keySet().stream().findFirst().orElseThrow());
        List<Ad> candidates = adRepository.findRecommendationCandidates(new ArrayList<>(categories.keySet()))
                .stream()
                .filter(ad -> PriceRange.definePriceRangeByPrice(ad.getPrice()) == topPriceRange)
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }

        return candidates.stream()
                .map(adImageService::toDtoWithPublicImageUrls)
                .toList();
    }

    private void restoreProfileFromDb(Long userId) {
        UserViewStatistics stats = userViewStatisticsService.getByUserId(userId).orElse(null);
        if (stats == null) {
            return;
        }
        redisProfileService.restoreFromDb(userId, stats.getCategoryStats(), stats.getPriceStats());
    }
}
