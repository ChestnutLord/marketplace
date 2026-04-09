package com.dimidev.marketplace.dto.category;

public record CategoryDto(
        Long id,
        String name,
        Long parentId) {
}
