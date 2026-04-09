package com.dimidev.marketplace.dto.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CommentCreateUpdateDto(
        @Positive(message = "ID родительского комментария должен быть положительным")
        Long parentId,

        @NotBlank(message = "Текст комментария обязателен")
        @Size(max = 5000, message = "Текст комментария не должен превышать 5000 символов")
        String text
) {
}
