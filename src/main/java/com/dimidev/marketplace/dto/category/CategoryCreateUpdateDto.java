package com.dimidev.marketplace.dto.category;

import com.dimidev.marketplace.model.category.CategoryStatus;
import jakarta.validation.constraints.*;

public record CategoryCreateUpdateDto(
        @NotBlank(message = "Название категории обязательно")
        @Size(max = 255)
        String name,
        @Positive(message = "ID родительской категории должен быть положительным")
        Long parentId,
        CategoryStatus status
) {
}
