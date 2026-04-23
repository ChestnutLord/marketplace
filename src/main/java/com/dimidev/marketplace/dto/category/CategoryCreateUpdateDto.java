package com.dimidev.marketplace.dto.category;

import com.dimidev.marketplace.model.category.CategoryStatus;
import jakarta.validation.constraints.*;

public record CategoryCreateUpdateDto(
        @NotBlank(message = "Название категории обязательно")
        @Size(max = 255, message = "Название категории не должно превышать 255 символов")
        String name,
        @Min(value = 1, message = "ID родительской категории должен быть больше или равен 1")
        Long parentId,
        CategoryStatus status){
}
