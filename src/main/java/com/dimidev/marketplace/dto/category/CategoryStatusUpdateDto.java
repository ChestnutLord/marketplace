package com.dimidev.marketplace.dto.category;

import com.dimidev.marketplace.model.category.CategoryStatus;
import jakarta.validation.constraints.NotNull;

public record CategoryStatusUpdateDto(
        @NotNull(message = "Статус категории обязателен")
        CategoryStatus status
) {
}
