package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.user.AvatarResponse;
import com.dimidev.marketplace.dto.user.UserCreateUpdateDto;
import com.dimidev.marketplace.dto.user.UserDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.data.web.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Users", description = "Управление пользователями")
public interface UserApi {

    @Operation(summary = "Обновить пользователя по id")
    UserDto update(@Min(value = 1, message = "id должен быть больше или равен 1") Long id,
                   @Valid UserCreateUpdateDto dto);

    @Operation(summary = "Получить пользователя по id")
    UserDto getById(@Min(value = 1, message = "id должен быть больше или равен 1") Long id);

    @Operation(summary = "Получить всех пользователей")
    PagedModel<UserDto> getAll(@Min(value = 0, message = "page должен быть больше или равен 0") int page,
                               @Min(value = 1, message = "size должен быть больше или равен 1")
                               @Max(value = 100, message = "size должен быть меньше или равен 100") int size);

    @Operation(summary = "Удалить пользователя по id")
    void deleteById(@Min(value = 1, message = "id должен быть больше или равен 1") Long id);

    @Operation(
            summary = "Установить или изменить фото профиля (аватар)",
            requestBody = @RequestBody(
                    content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)
            )
    )
    AvatarResponse uploadAvatar(@Min(value = 1, message = "id должен быть больше или равен 1") Long id,
                                @Parameter(description = "Файл изображения (фото)", content = @Content(mediaType = "application/octet-stream")) MultipartFile file);
}
