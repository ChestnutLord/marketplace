package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import com.dimidev.marketplace.dto.category.CategoryChangeAndDeleteResultDto;
import com.dimidev.marketplace.dto.category.CategoryStatusUpdateDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.web.PagedModel;

@Tag(name = "Categories", description = "Управление категориями")
public interface CategoryApi {

    @Operation(summary = "Создать категорию")
    CategoryDto create(@Valid CategoryCreateUpdateDto dto);

    @Operation(summary = "Обновить категорию по id")
    CategoryDto update(@Min(value = 1, message = "id должен быть больше или равен 1") Long id,
                       @Valid CategoryCreateUpdateDto dto);

    @Operation(summary = "Частично обновить статус категории по id")
    CategoryDto patchStatus(@Min(value = 1, message = "id должен быть больше или равен 1") Long id,
                            @Valid CategoryStatusUpdateDto dto);

    @Operation(summary = "Получить категорию по id")
    CategoryDto getById(@Min(value = 1, message = "id должен быть больше или равен 1") Long id);

    @Operation(summary = "Получить все родительские категории")
    PagedModel<CategoryDto> getAllParentCats(@Min(value = 0, message = "page должен быть больше или равен 0") int page,
                                             @Min(value = 1, message = "size должен быть больше или равен 1")
                                             @Max(value = 100, message = "size должен быть меньше или равен 100") int size);

    @Operation(summary = "Получить все под-категории по id родительской категории")
    PagedModel<CategoryDto> getAllSubcatsByParentId(@Min(value = 1, message = "parentId должен быть больше или равен 1") Long parentId,
                                                    @Min(value = 0, message = "page должен быть больше или равен 0") int page,
                                                    @Min(value = 1, message = "size должен быть больше или равен 1")
                                                    @Max(value = 100, message = "size должен быть меньше или равен 100") int size);

    @Operation(summary = "Удалить категорию по id")
    void deleteById(@Min(value = 1, message = "id должен быть больше или равен 1") Long id);

    @Operation(summary = "Замена подкатегории: перенос объявлений на целевую и удаление исходной подкатегории")
    CategoryChangeAndDeleteResultDto changeAndDelete(@Min(value = 1, message = "sourceSubcategoryId должен быть больше или равен 1") Long sourceSubcategoryId,
                                                     @Min(value = 1, message = "targetSubcategoryId должен быть больше или равен 1") Long targetSubcategoryId);
}