package com.dimidev.marketplace.dto.category;

import com.dimidev.marketplace.model.CategoryStatus;

public record CategoryDto(
        Long id,
        String name,
        Long parentId,
        CategoryStatus status) {
}
