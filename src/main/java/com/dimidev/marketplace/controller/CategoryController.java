package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.CategoryApi;
import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import com.dimidev.marketplace.dto.category.CategoryChangeAndDeleteResultDto;
import com.dimidev.marketplace.dto.category.CategoryStatusUpdateDto;
import com.dimidev.marketplace.service.category.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.web.PagedModel;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/categories")
@RequiredArgsConstructor
@Validated
@Slf4j
public class CategoryController implements CategoryApi {

    private final CategoryService categoryService;

    @Override
    @PostMapping
    public CategoryDto create(@RequestBody CategoryCreateUpdateDto dto) {
        log.info("Получен запрос на создание категории");
        return categoryService.create(dto);
    }

    @Override
    @PutMapping("/{id}")
    public CategoryDto update(@PathVariable Long id, @RequestBody CategoryCreateUpdateDto dto) {
        log.info("Получен запрос на обновление категории id={}", id);
        return categoryService.update(id, dto);
    }

    @Override
    @PatchMapping("/{id}/status")
    public CategoryDto patchStatus(@PathVariable Long id, @RequestBody CategoryStatusUpdateDto dto) {
        log.info("Получен запрос на обновление статуса категории id={}", id);
        return categoryService.updateStatus(id, dto.status());
    }

    @Override
    @GetMapping("/{id}")
    public CategoryDto getById(@PathVariable Long id) {
        log.info("Получен запрос на получение категории id={}", id);
        return categoryService.getById(id);
    }

    @Override
    @GetMapping("/parents")
    public PagedModel<CategoryDto> getAllParentCats(@RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        log.info("Получен запрос на получение родительских категорий");
        return categoryService.getAllParentCats(page, size);
    }

    @Override
    @GetMapping("/parents/{parentId}")
    public PagedModel<CategoryDto> getAllSubcatsByParentId(@PathVariable Long parentId,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        log.info("Получен запрос на получение подкатегорий по parentId={}", parentId);
        return categoryService.getAllSubcatsByParentId(parentId, page, size);
    }

    @Override
    @DeleteMapping("/{id}")
    public void deleteById(@PathVariable Long id) {
        log.info("Получен запрос на удаление категории id={}", id);
        categoryService.deleteById(id);
    }

    @Override
    @PostMapping("/subcategory-replacements")
    public CategoryChangeAndDeleteResultDto changeAndDelete(@RequestParam Long sourceSubcategoryId,
                                                            @RequestParam Long targetSubcategoryId) {
        log.info("Получен запрос на замену подкатегории sourceId={}, targetId={}", sourceSubcategoryId, targetSubcategoryId);
        return categoryService.changeAndDelete(sourceSubcategoryId, targetSubcategoryId);
    }
}

