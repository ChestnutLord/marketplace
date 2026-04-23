package com.dimidev.marketplace.service;

import com.dimidev.marketplace.service.ad.*;
import com.dimidev.marketplace.service.comment.*;
import com.dimidev.marketplace.service.category.*;
import com.dimidev.marketplace.service.leaderboard.*;
import com.dimidev.marketplace.service.notification.*;
import com.dimidev.marketplace.service.outbox.*;
import com.dimidev.marketplace.service.storage.*;
import com.dimidev.marketplace.service.user.*;
import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import org.springframework.data.web.PagedModel;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.CategoryMapper;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.category.CategoryStatus;
import com.dimidev.marketplace.dto.category.CategoryChangeAndDeleteResultDto;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.repository.CategoryRepository;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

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
    @Mock
    private AdRepository adRepository;
    @Mock
    private ResourceOwnershipService resourceOwnershipService;
    @Mock
    private OutboxService outboxService;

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
        given(categoryMapper.toDto(saved)).willReturn(new CategoryDto(2L, "Child", 10L, CategoryStatus.ACTIVE));

        //when
        CategoryDto dto = categoryService.create(new CategoryCreateUpdateDto("Child", 10L, null));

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
        assertThatThrownBy(() -> categoryService.create(new CategoryCreateUpdateDto("x", 99L, null)))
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
        assertThatThrownBy(() -> categoryService.create(new CategoryCreateUpdateDto("x", 10L, null)))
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
        assertThatThrownBy(() -> categoryService.create(new CategoryCreateUpdateDto("x", 10L, null)))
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
        assertThatThrownBy(() -> categoryService.update(1L, new CategoryCreateUpdateDto("N", 88L, null)))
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
        assertThatThrownBy(() -> categoryService.update(1L, new CategoryCreateUpdateDto("N", 1L, null)))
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
        assertThatThrownBy(() -> categoryService.update(1L, new CategoryCreateUpdateDto("N", 88L, null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("только корневую категорию");
    }

    @Test
    @DisplayName("update keeps existing parent when parentId is not provided")
    void givenSubcategoryAndNullParentId_whenUpdate_thenKeepsParent() {
        //given
        Category root = DataUtils.newCategory(10L, "Root");
        Category existing = DataUtils.newCategory(1L, "Old", root);
        given(categoryRepository.findById(1L)).willReturn(Optional.of(existing));
        given(categoryRepository.save(existing)).willReturn(existing);
        given(categoryMapper.toDto(existing)).willReturn(new CategoryDto(1L, "New", 10L, CategoryStatus.ACTIVE));

        //when
        CategoryDto result = categoryService.update(1L, new CategoryCreateUpdateDto("New", null, null));

        //then
        assertThat(existing.getParent()).isEqualTo(root);
        assertThat(result.parentId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("update changes category status when status is provided")
    void givenStatusInUpdateRequest_whenUpdate_thenChangesStatus() {
        //given
        Category existing = DataUtils.newCategory(1L, "Old");
        existing.setStatus(CategoryStatus.DISABLED_FOR_NEW_ADS);
        given(categoryRepository.findById(1L)).willReturn(Optional.of(existing));
        given(categoryRepository.save(existing)).willReturn(existing);
        given(categoryMapper.toDto(existing)).willReturn(new CategoryDto(1L, "New", null, CategoryStatus.ACTIVE));

        //when
        CategoryDto result = categoryService.update(1L, new CategoryCreateUpdateDto("New", null, CategoryStatus.ACTIVE));

        //then
        assertThat(existing.getStatus()).isEqualTo(CategoryStatus.ACTIVE);
        assertThat(result.status()).isEqualTo(CategoryStatus.ACTIVE);
    }

    @Test
    @DisplayName("updateStatus changes only status and returns dto")
    void givenStatusAndCategoryId_whenUpdateStatus_thenChangesStatus() {
        //given
        Category existing = DataUtils.newCategory(1L, "Old");
        existing.setStatus(CategoryStatus.ACTIVE);
        given(categoryRepository.findById(1L)).willReturn(Optional.of(existing));
        given(categoryRepository.save(existing)).willReturn(existing);
        given(categoryMapper.toDto(existing)).willReturn(
                new CategoryDto(1L, "Old", null, CategoryStatus.DISABLED_FOR_NEW_ADS)
        );

        //when
        CategoryDto result = categoryService.updateStatus(1L, CategoryStatus.DISABLED_FOR_NEW_ADS);

        //then
        assertThat(existing.getStatus()).isEqualTo(CategoryStatus.DISABLED_FOR_NEW_ADS);
        assertThat(result.status()).isEqualTo(CategoryStatus.DISABLED_FOR_NEW_ADS);
    }

    @Test
    @DisplayName("getById returns DTO from mapper")
    void givenCategory_whenGetById_thenReturnsDto() {
        //given
        Category cat = DataUtils.newCategory(3L, "C");
        given(resourceOwnershipService.isCurrentUserAdmin()).willReturn(false);
        given(categoryRepository.findByIdAndStatus(3L, CategoryStatus.ACTIVE)).willReturn(Optional.of(cat));
        given(categoryMapper.toDto(cat)).willReturn(new CategoryDto(3L, "C", null, CategoryStatus.ACTIVE));

        //when
        CategoryDto dto = categoryService.getById(3L);

        //then
        assertThat(dto.name()).isEqualTo("C");
    }

    @Test
    @DisplayName("getById throws NotFoundException for non-admin when category is inactive")
    void givenInactiveCategoryAndNonAdmin_whenGetById_thenThrowsNotFound() {
        //given
        given(resourceOwnershipService.isCurrentUserAdmin()).willReturn(false);
        given(categoryRepository.findByIdAndStatus(3L, CategoryStatus.ACTIVE)).willReturn(Optional.empty());

        //when
        //then
        assertThatThrownBy(() -> categoryService.getById(3L))
                .isInstanceOf(NotFoundException.class);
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
        given(resourceOwnershipService.isCurrentUserAdmin()).willReturn(false);
        given(categoryRepository.findByParentIsNullAndStatus(org.mockito.ArgumentMatchers.eq(CategoryStatus.ACTIVE), any(Pageable.class)))
                .willReturn(new PageImpl<>(list));
        given(categoryMapper.toDto(any(Category.class))).willReturn(new CategoryDto(1L, "Root", null, CategoryStatus.ACTIVE));

        //when
        PagedModel<CategoryDto> result = categoryService.getAllParentCats(0, 20);

        //then
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("getAllSubcatsByParentId maps children for parent id")
    void givenParentId_whenGetAllSubcatsByParentId_thenReturnsChildren() {
        //given
        List<Category> list = List.of(DataUtils.newCategory(2L, "Sub"));
        given(resourceOwnershipService.isCurrentUserAdmin()).willReturn(false);
        given(categoryRepository.findByParentIdAndStatus(org.mockito.ArgumentMatchers.eq(5L), org.mockito.ArgumentMatchers.eq(CategoryStatus.ACTIVE), any(Pageable.class)))
                .willReturn(new PageImpl<>(list));
        given(categoryMapper.toDto(any(Category.class))).willReturn(new CategoryDto(2L, "Sub", 5L, CategoryStatus.ACTIVE));

        //when
        PagedModel<CategoryDto> result = categoryService.getAllSubcatsByParentId(5L, 0, 20);

        //then
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("deleteById loads category then deletes by id")
    void givenCategory_whenDeleteById_thenDeletesById() {
        //given
        Category cat = DataUtils.newCategory(7L, "ToDelete");
        cat.setStatus(CategoryStatus.ACTIVE);
        given(categoryRepository.findById(7L)).willReturn(Optional.of(cat));
        given(adRepository.countByCategoryIdIn(List.of(7L))).willReturn(0L);

        //when
        categoryService.deleteById(7L);

        //then
        verify(categoryRepository).deleteById(7L);
    }

    @Test
    @DisplayName("deleteById throws conflict when category has linked ads")
    void givenCategoryWithAds_whenDeleteById_thenThrowsConflict() {
        //given
        Category cat = DataUtils.newCategory(7L, "ToDelete");
        cat.setStatus(CategoryStatus.ACTIVE);
        given(categoryRepository.findById(7L)).willReturn(Optional.of(cat));
        given(adRepository.countByCategoryIdIn(List.of(7L))).willReturn(3L);

        //when
        //then
        assertThatThrownBy(() -> categoryService.deleteById(7L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Нельзя удалить категорию");
    }

    @Test
    @DisplayName("changeAndDelete moves ads and deletes source subcategory")
    void givenSubcategoryAndTarget_whenChangeAndDelete_thenMovesAndDeletes() {
        //given
        Category source = DataUtils.newCategory(3L, "Phones");
        source.setStatus(CategoryStatus.DISABLED_FOR_NEW_ADS);
        Category parent = DataUtils.newCategory(1L, "Electronics");
        source.setParent(parent);

        Category target = DataUtils.newCategory(4L, "Laptops");
        target.setStatus(CategoryStatus.ACTIVE);
        target.setParent(parent);

        given(categoryRepository.findById(3L)).willReturn(Optional.of(source));
        given(categoryRepository.findById(4L)).willReturn(Optional.of(target));
        given(adRepository.reassignCategories(4L, 3L)).willReturn(8);

        //when
        CategoryChangeAndDeleteResultDto result = categoryService.changeAndDelete(3L, 4L);

        //then
        assertThat(result.deletedSubcategoryId()).isEqualTo(3L);
        assertThat(result.targetSubcategoryId()).isEqualTo(4L);
        assertThat(result.movedAdsCount()).isEqualTo(8);
        verify(categoryRepository).deleteById(3L);
    }

    @Test
    @DisplayName("changeAndDelete throws conflict when source subcategory is not blocked")
    void givenActiveSourceSubcategory_whenChangeAndDelete_thenThrowsConflict() {
        //given
        Category source = DataUtils.newCategory(3L, "Phones");
        source.setStatus(CategoryStatus.ACTIVE);
        Category parent = DataUtils.newCategory(1L, "Electronics");
        source.setParent(parent);
        given(categoryRepository.findById(3L)).willReturn(Optional.of(source));

        //when
        //then
        assertThatThrownBy(() -> categoryService.changeAndDelete(3L, 4L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("должна быть заблокирована");
    }

}
