package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.comment.CommentCreateUpdateDto;
import com.dimidev.marketplace.dto.comment.CommentDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;

@Tag(name = "Comments", description = "Комментарии к объявлению")
public interface CommentApi {

    @Operation(summary = "Создать комментарий")
    CommentDto create(@Min(value = 1, message = "adId должен быть больше или равен 1") Long adId,
                      @Valid CommentCreateUpdateDto dto);

    @Operation(summary = "Получить все комментарии к выбранному объявлению")
    List<CommentDto> getByAdId(@Min(value = 1, message = "adId должен быть больше или равен 1") Long adId);

    @Operation(summary = "Обновить текст комментария")
    CommentDto update(@Min(value = 1, message = "adId должен быть больше или равен 1") Long adId,
                      @Min(value = 1, message = "id должен быть больше или равен 1") Long id,
                      @Valid CommentCreateUpdateDto dto);

    @Operation(summary = "Удалить комментарий")
    void deleteById(@Min(value = 1, message = "adId должен быть больше или равен 1") Long adId,
                    @Min(value = 1, message = "id должен быть больше или равен 1") Long id);
}
