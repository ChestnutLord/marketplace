package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.CategoryApi;
import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import com.dimidev.marketplace.dto.category.CategoryChangeAndDeleteResultDto;
import com.dimidev.marketplace.dto.category.CategoryStatusUpdateDto;
import com.dimidev.marketplace.service.category.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/categories")
@RequiredArgsConstructor
@Validated
public class CategoryController implements CategoryApi {

    private final CategoryService categoryService;

    @Override
    @PostMapping
    public CategoryDto create(@RequestBody CategoryCreateUpdateDto dto) {
        return categoryService.create(dto);
    }

    @Override
    @PutMapping("/{id}")
    public CategoryDto update(@PathVariable Long id, @RequestBody CategoryCreateUpdateDto dto) {
        return categoryService.update(id, dto);
    }

    @Override
    @PatchMapping("/{id}/status")
    public CategoryDto patchStatus(@PathVariable Long id, @RequestBody CategoryStatusUpdateDto dto) {
        return categoryService.updateStatus(id, dto.status());
    }

    @Override
    @GetMapping("/{id}")
    public CategoryDto getById(@PathVariable Long id) {
        return categoryService.getById(id);
    }

    @Override
    @GetMapping("/parents")
    public List<CategoryDto> getAllParentCats() {
        return categoryService.getAllParentCats();
    }

    @Override
    @GetMapping("/parents/{parentId}")
    public List<CategoryDto> getAllSubcatsByParentId(@PathVariable Long parentId) {
        return categoryService.getAllSubcatsByParentId(parentId);
    }

    @Override
    @DeleteMapping("/{id}")
    public void deleteById(@PathVariable Long id) {
        categoryService.deleteById(id);
    }

    @Override
    @PostMapping("/subcategory-replacements")
    public CategoryChangeAndDeleteResultDto changeAndDelete(@RequestParam Long sourceSubcategoryId,
                                                            @RequestParam Long targetSubcategoryId) {
        return categoryService.changeAndDelete(sourceSubcategoryId, targetSubcategoryId);
    }
}

