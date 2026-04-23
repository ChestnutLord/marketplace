package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.RecommendationApi;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.service.recommendation.RecommendationService;
import com.dimidev.marketplace.service.user.CurrentUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/recommendations")
@RequiredArgsConstructor
@Slf4j
public class RecommendationController implements RecommendationApi {

    private final RecommendationService recommendationService;
    private final CurrentUserService currentUserService;

    @Override
    @GetMapping
    public List<AdDto> getRecommendations() {
        log.info("Получен запрос на получение рекомендаций");
        Long userId = currentUserService.getRequiredUser().getId();
        return recommendationService.getRecommendations(userId);
    }
}
