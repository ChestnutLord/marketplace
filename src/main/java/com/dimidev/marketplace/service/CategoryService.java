package com.dimidev.marketplace.service;

import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.CategoryMapper;
import com.dimidev.marketplace.model.Category;
import com.dimidev.marketplace.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final CategoryRepository categoryRepository;

    @Transactional
    public CategoryDto create(CategoryCreateUpdateDto dto) {
        Category category = categoryMapper.toModel(dto);
        if (dto.parentId() != null) {
            Category parentCat = getEntityById(dto.parentId());
            category.setParent(parentCat);
        }
        Category saved = categoryRepository.save(category);
        log.info("category created: categoryId={} parentId={}", saved.getId(), dto.parentId());
        return categoryMapper.toDto(saved);
    }

    @Transactional
    public CategoryDto update(Long id, CategoryCreateUpdateDto dto) {
        Category category = getEntityById(id);
        if (dto.parentId() != null) {
            Category parentCat = getEntityById(dto.parentId());
            category.setParent(parentCat);
        } else {
            category.setParent(null);
        }
        category.setName(dto.name());
        Category saved = categoryRepository.save(category);
        log.info("category updated: categoryId={} parentId={}", id, dto.parentId());
        return categoryMapper.toDto(saved);
    }

    public CategoryDto getById(Long id) {
        return categoryMapper.toDto(getEntityById(id));
    }

    public Category getEntityById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Категория с id= " + id + " не найдена"));
    }

    public List<CategoryDto> getAllParentCats() {
        return categoryMapper.toListDto(categoryRepository.findByParentIsNull());
    }

    public List<CategoryDto> getAllSubcatsByParentId(Long parentId) {
        return categoryMapper.toListDto(categoryRepository.findByParentId(parentId));
    }

    @Transactional
    public void deleteById(Long id) {
        getEntityById(id);
        categoryRepository.deleteById(id);
        log.info("category deleted: categoryId={}", id);
    }
}
