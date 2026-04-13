package com.dimidev.marketplace.service;

import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.CategoryMapper;
import com.dimidev.marketplace.model.Category;
import com.dimidev.marketplace.repository.CategoryRepository;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    @DisplayName("create saves category and sets parent when parentId is provided")
    void givenParentId_whenCreate_thenSavesWithParent() {
        //given
        Category model = DataUtils.newCategory(null, "Child");
        Category parent = DataUtils.newCategory(10L, "Parent");
        given(categoryMapper.toModel(any(CategoryCreateUpdateDto.class))).willReturn(model);
        given(categoryRepository.findById(10L)).willReturn(Optional.of(parent));
        Category saved = DataUtils.newCategory(2L, "Child", parent);
        given(categoryRepository.save(model)).willReturn(saved);
        given(categoryMapper.toDto(saved)).willReturn(new CategoryDto(2L, "Child", 10L));

        //when
        CategoryDto dto = categoryService.create(new CategoryCreateUpdateDto("Child", 10L));

        //then
        assertThat(dto.id()).isEqualTo(2L);
        assertThat(dto.parentId()).isEqualTo(10L);
        verify(categoryRepository).save(model);
    }

    @Test
    @DisplayName("create throws NotFoundException when parent category does not exist")
    void givenMissingParent_whenCreate_thenThrowsNotFound() {
        //given
        Category model = DataUtils.newCategory(null, "x");
        given(categoryMapper.toModel(any())).willReturn(model);
        given(categoryRepository.findById(99L)).willReturn(Optional.empty());

        //when
        //then
        assertThatThrownBy(() -> categoryService.create(new CategoryCreateUpdateDto("x", 99L)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("create throws ApiException when parent category is not root")
    void givenNonRootParent_whenCreate_thenThrowsBadRequest() {
        //given
        Category model = DataUtils.newCategory(null, "x");
        given(categoryMapper.toModel(any())).willReturn(model);

        Category root = DataUtils.newCategory(1L, "Root");
        Category nonRootParent = DataUtils.newCategory(10L, "Child", root);
        given(categoryRepository.findById(10L)).willReturn(Optional.of(nonRootParent));

        //when
        //then
        assertThatThrownBy(() -> categoryService.create(new CategoryCreateUpdateDto("x", 10L)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("только корневую категорию");
    }

    @Test
    @DisplayName("create throws ApiException when parentId equals category id")
    void givenSameIdAsParent_whenCreate_thenThrowsBadRequest() {
        //given
        Category model = DataUtils.newCategory(10L, "x");
        given(categoryMapper.toModel(any())).willReturn(model);

        //when
        //then
        assertThatThrownBy(() -> categoryService.create(new CategoryCreateUpdateDto("x", 10L)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("не может быть родителем самой себе");
    }

    @Test
    @DisplayName("update throws NotFoundException when new parentId does not exist")
    void givenMissingNewParent_whenUpdate_thenThrowsNotFound() {
        //given
        Category existing = DataUtils.newCategory(1L, "Old");
        given(categoryRepository.findById(1L)).willReturn(Optional.of(existing));
        given(categoryRepository.findById(88L)).willReturn(Optional.empty());

        //when
        //then
        assertThatThrownBy(() -> categoryService.update(1L, new CategoryCreateUpdateDto("N", 88L)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("update throws ApiException when parentId equals category id")
    void givenSameIdAsParent_whenUpdate_thenThrowsBadRequest() {
        //given
        Category existing = DataUtils.newCategory(1L, "Old");
        given(categoryRepository.findById(1L)).willReturn(Optional.of(existing));

        //when
        //then
        assertThatThrownBy(() -> categoryService.update(1L, new CategoryCreateUpdateDto("N", 1L)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("не может быть родителем самой себе");
    }

    @Test
    @DisplayName("update throws ApiException when new parent category is not root")
    void givenNonRootParent_whenUpdate_thenThrowsBadRequest() {
        //given
        Category existing = DataUtils.newCategory(1L, "Old");
        Category root = DataUtils.newCategory(10L, "Root");
        Category nonRootParent = DataUtils.newCategory(88L, "Child", root);
        given(categoryRepository.findById(1L)).willReturn(Optional.of(existing));
        given(categoryRepository.findById(88L)).willReturn(Optional.of(nonRootParent));

        //when
        //then
        assertThatThrownBy(() -> categoryService.update(1L, new CategoryCreateUpdateDto("N", 88L)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("только корневую категорию");
    }

    @Test
    @DisplayName("update throws ApiException when trying to remove parent from subcategory")
    void givenSubcategoryAndNullParentId_whenUpdate_thenThrowsBadRequest() {
        //given
        Category root = DataUtils.newCategory(10L, "Root");
        Category existing = DataUtils.newCategory(1L, "Old", root);
        given(categoryRepository.findById(1L)).willReturn(Optional.of(existing));

        //when
        //then
        assertThatThrownBy(() -> categoryService.update(1L, new CategoryCreateUpdateDto("New", null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Нельзя сделать подкатегорию корневой");
    }

    @Test
    @DisplayName("getById returns DTO from mapper")
    void givenCategory_whenGetById_thenReturnsDto() {
        //given
        Category cat = DataUtils.newCategory(3L, "C");
        given(categoryRepository.findById(3L)).willReturn(Optional.of(cat));
        given(categoryMapper.toDto(cat)).willReturn(new CategoryDto(3L, "C", null));

        //when
        CategoryDto dto = categoryService.getById(3L);

        //then
        assertThat(dto.name()).isEqualTo("C");
    }

    @Test
    @DisplayName("getEntityById throws NotFoundException when category is missing")
    void givenCategoryMissing_whenGetEntityById_thenThrowsNotFound() {
        //given
        given(categoryRepository.findById(1L)).willReturn(Optional.empty());

        //when
        //then
        assertThatThrownBy(() -> categoryService.getEntityById(1L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("getAllParentCats maps root categories from repository")
    void givenRootCategories_whenGetAllParentCats_thenMapsFromRepository() {
        //given
        List<Category> list = List.of(DataUtils.newRootCategory("Root"));
        given(categoryRepository.findByParentIsNull()).willReturn(list);
        given(categoryMapper.toListDto(list)).willReturn(List.of(new CategoryDto(1L, "Root", null)));

        //when
        List<CategoryDto> result = categoryService.getAllParentCats();

        //then
        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("getAllSubcatsByParentId maps children for parent id")
    void givenParentId_whenGetAllSubcatsByParentId_thenReturnsChildren() {
        //given
        List<Category> list = List.of(DataUtils.newCategory(2L, "Sub"));
        given(categoryRepository.findByParentId(5L)).willReturn(list);
        given(categoryMapper.toListDto(list)).willReturn(List.of(new CategoryDto(2L, "Sub", 5L)));

        //when
        List<CategoryDto> result = categoryService.getAllSubcatsByParentId(5L);

        //then
        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("deleteById loads category then deletes by id")
    void givenCategory_whenDeleteById_thenDeletesById() {
        //given
        Category cat = DataUtils.newCategory(7L, "ToDelete");
        given(categoryRepository.findById(7L)).willReturn(Optional.of(cat));

        //when
        categoryService.deleteById(7L);

        //then
        verify(categoryRepository).deleteById(7L);
    }
}
