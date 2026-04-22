package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.ad.AdDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;

import java.util.List;

@Tag(name = "Favorites", description = "Избранные объявления пользователя")
public interface FavoriteAdApi {

    @Operation(summary = "Добавить объявление в избранное пользователя")
    void addById(@Min(value = 1, message = "userId должен быть больше или равен 1") Long userId,
                 @Min(value = 1, message = "adId должен быть больше или равен 1") Long adId);

    @Operation(summary = "Получить избранные объявления пользователя")
    List<AdDto> getAll(@Min(value = 1, message = "userId должен быть больше или равен 1") Long userId);

    @Operation(summary = "Удалить объявление из избранного пользователя")
    void deleteById(@Min(value = 1, message = "userId должен быть больше или равен 1") Long userId,
                    @Min(value = 1, message = "adId должен быть больше или равен 1") Long adId);
}
