package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.ad.AdDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.web.PagedModel;

@Tag(name = "Favorites", description = "Избранные объявления пользователя")
public interface FavoriteAdApi {

    @Operation(summary = "Добавить объявление в избранное пользователя")
    void addById(@Min(value = 1, message = "userId должен быть больше или равен 1") Long userId,
                 @Min(value = 1, message = "adId должен быть больше или равен 1") Long adId);

    @Operation(summary = "Получить избранные объявления пользователя")
    PagedModel<AdDto> getAll(@Min(value = 1, message = "userId должен быть больше или равен 1") Long userId,
                             @Min(value = 0, message = "page должен быть больше или равен 0") int page,
                             @Min(value = 1, message = "size должен быть больше или равен 1")
                             @Max(value = 100, message = "size должен быть меньше или равен 100") int size);

    @Operation(summary = "Удалить объявление из избранного пользователя")
    void deleteById(@Min(value = 1, message = "userId должен быть больше или равен 1") Long userId,
                    @Min(value = 1, message = "adId должен быть больше или равен 1") Long adId);
}
