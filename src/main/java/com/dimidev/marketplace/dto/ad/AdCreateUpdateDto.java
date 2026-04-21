package com.dimidev.marketplace.dto.ad;

import com.dimidev.marketplace.model.ad.Condition;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record AdCreateUpdateDto(
        @NotBlank(message = "Название объявления обязательно")
        @Size(max = 255)
        String title,

        @NotNull(message = "Укажите категорию объявления")
        @Positive(message = "ID категории должен быть положительным")
        Long categoryId,

        @NotBlank(message = "Описание объявления обязательно")
        @Size(max = 10_000)
        String description,

        @NotNull(message = "Укажите цену")
        @PositiveOrZero(message = "Цена не может быть отрицательной")
        @Digits(integer = 10, fraction = 2, message = "Цена: до 10 знаков до запятой и 2 после")
        BigDecimal price,
        
        @NotNull(message = "Укажите состояние товара")
        Condition condition
) {
}
