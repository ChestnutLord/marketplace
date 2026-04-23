package com.dimidev.marketplace.dto.comment;

import java.time.ZonedDateTime;

public record CommentDto(
        Long id,
        Long adId,
        Long authorId,
        Long parentId,
        String text,
        ZonedDateTime createdAt
) {
}
