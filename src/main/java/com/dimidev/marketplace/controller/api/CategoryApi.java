package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import com.dimidev.marketplace.dto.category.CategoryChangeAndDeleteResultDto;
import com.dimidev.marketplace.dto.category.CategoryStatusUpdateDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import java.util.List;

@Tag(name = "Categories", description = "Управление категориями")
public interface CategoryApi {

    @Operation(summary = "Создать категорию")
    CategoryDto create(@Valid CategoryCreateUpdateDto dto);

    @Operation(summary = "Обновить категорию по id")
    CategoryDto update(@Min(1) Long id, @Valid CategoryCreateUpdateDto dto);

    @Operation(summary = "Частично обновить статус категории по id")
    CategoryDto patchStatus(@Min(1) Long id, @Valid CategoryStatusUpdateDto dto);

    @Operation(summary = "Получить категорию по id")
    CategoryDto getById(@Min(1) Long id);

    @Operation(summary = "Получить все родительские категории")
    List<CategoryDto> getAllParentCats();

    @Operation(summary = "Получить все под-категории по id родительской категории")
    List<CategoryDto> getAllSubcatsByParentId(@Min(1) Long parentId);

    @Operation(summary = "Удалить категорию по id")
    void deleteById(@Min(1) Long id);

    @Operation(summary = "Перенести объявления с подкатегории на другую и удалить исходную подкатегорию")
    CategoryChangeAndDeleteResultDto changeAndDelete(@Positive Long sourceSubcategoryId,
                                                     @Positive Long targetSubcategoryId);
}