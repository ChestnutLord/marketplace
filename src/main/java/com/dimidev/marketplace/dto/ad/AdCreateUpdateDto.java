package com.dimidev.marketplace.dto.ad;

import com.dimidev.marketplace.model.ad.Condition;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record AdCreateUpdateDto(
        @NotBlank(message = "Название объявления обязательно")
        @Size(max = 255, message = "Название объявления не должно превышать 255 символов")
        String title,

        @NotNull(message = "Укажите категорию объявления")
        @Min(value = 1, message = "ID категории должен быть больше или равен 1")
        Long categoryId,

        @NotBlank(message = "Описание объявления обязательно")
        @Size(max = 10_000, message = "Описание объявления не должно превышать 10000 символов")
        String description,

        @NotNull(message = "Укажите цену")
        @PositiveOrZero(message = "Цена не может быть отрицательной")
        @Digits(integer = 10, fraction = 2, message = "Цена: до 10 знаков до запятой и 2 после")
        BigDecimal price,
        
        @NotNull(message = "Укажите состояние товара")
        Condition condition
) {
}
