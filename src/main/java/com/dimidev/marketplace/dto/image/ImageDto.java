package com.dimidev.marketplace.dto.image;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record ImageDto(
        Long id,
        @JsonIgnore String fileName,
        String url,
        Integer position
) {
}