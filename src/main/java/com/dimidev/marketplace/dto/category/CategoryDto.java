package com.dimidev.marketplace.dto.category;

import com.dimidev.marketplace.model.category.CategoryStatus;

import java.io.Serializable;

public record CategoryDto(
        Long id,
        String name,
        Long parentId,
        CategoryStatus status) implements Serializable {

    private static final long serialVersionUID = 1L;
}
