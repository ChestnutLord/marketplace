package com.dimidev.marketplace.dto.comment;

import java.time.LocalDateTime;

public record CommentDto(
        Long id,
        Long adId,
        Long authorId,
        Long parentId,
        String text,
        LocalDateTime createdAt
) {
}
