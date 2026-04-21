package com.dimidev.marketplace.dto.ad;

import com.dimidev.marketplace.dto.image.ImageDto;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdDto(
        Long id,
        String title,
        Long authorId,
        Long categoryId,
        String description,
        BigDecimal price,
        Condition condition,
        Status status,
        LocalDateTime createdAt,
        List<ImageDto> images
) {
}
