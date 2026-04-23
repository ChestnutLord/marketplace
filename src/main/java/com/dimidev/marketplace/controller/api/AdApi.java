package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.ad.AdCreateUpdateDto;
import com.dimidev.marketplace.dto.ad.AdConditionParamDto;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.dto.ad.AdStatusParamDto;
import com.dimidev.marketplace.dto.ad.AdStatusUpdateDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.MediaType;
import org.springframework.data.web.PagedModel;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Ads", description = "Управление объявлениями")
public interface AdApi {

    @Operation(
            summary = "Создать объявление",
            requestBody = @RequestBody(
                    content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)
            )
    )
    AdDto create(@Valid AdCreateUpdateDto dto,
                 List<MultipartFile> images);

    @Operation(
            summary = "Обновить объявление по id",
            requestBody = @RequestBody(
                    content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)
            )
    )
    AdDto update(@Min(value = 1, message = "id должен быть больше или равен 1") Long id,
                 @Valid AdCreateUpdateDto dto,
                 List<Long> deleteImageIds,
                 List<MultipartFile> images);

    @Operation(summary = "Получить объявление по id")
    AdDto getById(@Min(value = 1, message = "id должен быть больше или равен 1") Long id);

    @Operation(summary = "Получить все объявления")
    PagedModel<AdDto> getAll(List<@Min(value = 1, message = "categoryId должен быть больше или равен 1") Long> categoryIds,
                             BigDecimal priceFrom,
                             BigDecimal priceTo,
                             AdConditionParamDto condition,
                             String query,
                             @Min(value = 0, message = "page должен быть больше или равен 0") int page,
                             @Min(value = 1, message = "size должен быть больше или равен 1")
                             @Max(value = 100, message = "size должен быть меньше или равен 100") int size);

    @Operation(summary = "Получить все объявления пользователя по id пользователя")
    PagedModel<AdDto> getAllByUserId(@Min(value = 1, message = "id должен быть больше или равен 1") Long id,
                                     List<@Min(value = 1, message = "categoryId должен быть больше или равен 1") Long> categoryIds,
                                     BigDecimal priceFrom,
                                     BigDecimal priceTo,
                                     AdConditionParamDto condition,
                                     List<AdStatusParamDto> statuses,
                                     @Min(value = 0, message = "page должен быть больше или равен 0") int page,
                                     @Min(value = 1, message = "size должен быть больше или равен 1")
                                     @Max(value = 100, message = "size должен быть меньше или равен 100") int size);

    @Operation(summary = "Удалить объявление по id")
    void deleteById(@Min(value = 1, message = "id должен быть больше или равен 1") Long id);

    @Operation(summary = "Изменить статус объявления по id")
    AdDto patchStatus(@Min(value = 1, message = "id должен быть больше или равен 1") Long id,
                      @Valid AdStatusUpdateDto dto);
}
