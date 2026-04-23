package com.dimidev.marketplace.dto.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record CommentCreateUpdateDto(
        @Min(value = 1, message = "ID родительского комментария должен быть больше или равен 1")
        Long parentId,

        @NotBlank(message = "Текст комментария обязателен")
        @Size(max = 5000, message = "Текст комментария не должен превышать 5000 символов")
        String text
) {
}
