package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.ad.AdDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;

import java.util.List;

@Tag(name = "Favorites", description = "Избранные объявления пользователя")
public interface FavoriteAdApi {

    @Operation(summary = "Добавить объявление в избранное пользователя")
    void addById(@Min(1) Long userId, @Min(1) Long adId);

    @Operation(summary = "Получить избранные объявления пользователя")
    List<AdDto> getAll(@Min(1) Long userId);

    @Operation(summary = "Удалить объявление из избранного пользователя")
    void deleteById(@Min(1) Long userId, @Min(1) Long adId);
}
