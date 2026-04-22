package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.ad.AdDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@Tag(name = "Recommendations", description = "Персональные рекомендации")
public interface RecommendationApi {

    @Operation(summary = "Получить персональные рекомендации")
    List<AdDto> getRecommendations();
}
