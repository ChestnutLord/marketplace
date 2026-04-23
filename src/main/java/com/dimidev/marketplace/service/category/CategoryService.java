package com.dimidev.marketplace.service.category;

import com.dimidev.marketplace.dto.category.CategoryCreateUpdateDto;
import com.dimidev.marketplace.dto.category.CategoryDto;
import org.springframework.data.web.PagedModel;
import com.dimidev.marketplace.config.CacheNames;
import com.dimidev.marketplace.event.AdCategoryChangedEvent;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.CategoryMapper;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.category.CategoryStatus;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.dto.category.CategoryChangeAndDeleteResultDto;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.repository.CategoryRepository;
import com.dimidev.marketplace.service.outbox.OutboxEventType;
import com.dimidev.marketplace.service.outbox.OutboxService;
import com.dimidev.marketplace.service.user.ResourceOwnershipService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategoryService {
    private final CategoryMapper categoryMapper;
    private final CategoryRepository categoryRepository;
    private final AdRepository adRepository;
    private final ResourceOwnershipService resourceOwnershipService;
    private final OutboxService outboxService;

    @CacheEvict(cacheNames = CacheNames.CATEGORIES, allEntries = true)
    @Transactional
    public CategoryDto create(CategoryCreateUpdateDto dto) {
        Category category = categoryMapper.toModel(dto);
        category.setStatus(CategoryStatus.ACTIVE);
        setParent(category, dto.parentId(), category.getId(), true);
        Category saved = categoryRepository.save(category);
        log.info("category created: categoryId={} parentId={}", saved.getId(), dto.parentId());
        return categoryMapper.toDto(saved);
    }

    @CacheEvict(cacheNames = CacheNames.CATEGORIES, allEntries = true)
    @Transactional
    public CategoryDto update(Long id, CategoryCreateUpdateDto dto) {
        Category category = getEntityById(id);
        if (dto.parentId() != null) {
            setParent(category, dto.parentId(), id, false);
        }
        category.setName(dto.name());
        if (dto.status() != null) {
            category.setStatus(dto.status());
        }
        Category saved = categoryRepository.save(category);
        log.info("category updated: categoryId={} parentId={} status={}", id, dto.parentId(), saved.getStatus());
        return categoryMapper.toDto(saved);
    }

    @CacheEvict(cacheNames = CacheNames.CATEGORIES, allEntries = true)
    @Transactional
    public CategoryDto updateStatus(Long id, CategoryStatus status) {
        Category category = getEntityById(id);
        category.setStatus(status);
        Category saved = categoryRepository.save(category);
        log.info("category status updated: categoryId={} status={}", id, saved.getStatus());
        return categoryMapper.toDto(saved);
    }

    public CategoryDto getById(Long id) {
        if (resourceOwnershipService.isCurrentUserAdmin()) {
            return categoryMapper.toDto(getEntityById(id));
        }
        Category category = categoryRepository.findByIdAndStatus(id, CategoryStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("Категория с id= " + id + " не найдена"));
        return categoryMapper.toDto(category);
    }

    public Category getEntityById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Категория с id= " + id + " не найдена"));
    }

    @Cacheable(
            cacheNames = CacheNames.CATEGORIES,
            key = "'parents:' + (@resourceOwnershipService.isCurrentUserAdmin() ? 'a' : 'p') + ':' + #page + ':' + #size"
    )
    public PagedModel<CategoryDto> getAllParentCats(int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        var categoriesPage = resourceOwnershipService.isCurrentUserAdmin()
                ? categoryRepository.findByParentIsNull(pageable)
                : categoryRepository.findByParentIsNullAndStatus(CategoryStatus.ACTIVE, pageable);
        return new PagedModel<>(categoriesPage.map(categoryMapper::toDto));
    }

    @Cacheable(
            cacheNames = CacheNames.CATEGORIES,
            key = "'children:' + (@resourceOwnershipService.isCurrentUserAdmin() ? 'a' : 'p') + ':' + #parentId + ':' + #page + ':' + #size"
    )
    public PagedModel<CategoryDto> getAllSubcatsByParentId(Long parentId, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        var categoriesPage = resourceOwnershipService.isCurrentUserAdmin()
                ? categoryRepository.findByParentId(parentId, pageable)
                : categoryRepository.findByParentIdAndStatus(parentId, CategoryStatus.ACTIVE, pageable);
        return new PagedModel<>(categoriesPage.map(categoryMapper::toDto));
    }

    @CacheEvict(cacheNames = CacheNames.CATEGORIES, allEntries = true)
    @Transactional
    public void deleteById(Long id) {
        Category category = getEntityById(id);
        List<Long> categoryIds = collectAffectedCategoryIds(category);
        long blockingAds = adRepository.countByCategoryIdIn(categoryIds);
        if (blockingAds > 0) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Нельзя удалить категорию: есть связанные объявления. Сначала перенесите их в другую подкатегорию");
        }
        categoryRepository.deleteById(id);
        log.info("category deleted: categoryId={}", id);
    }

    // перенос всех объявлений с подкатегории на другую активную подкатегорию и удалить исходную.
    @CacheEvict(cacheNames = CacheNames.CATEGORIES, allEntries = true)
    @Transactional
    public CategoryChangeAndDeleteResultDto changeAndDelete(Long sourceSubcategoryId, Long targetSubcategoryId) {
        Category source = getEntityById(sourceSubcategoryId);
        if (source.getParent() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Перенос и удаление доступны только для подкатегории");
        }
        if (source.getStatus() != CategoryStatus.DISABLED_FOR_NEW_ADS) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Исходная подкатегория должна быть заблокирована для новых объявлений");
        }
        Category targetSubcategory = requireActiveSubcategory(sourceSubcategoryId, targetSubcategoryId);
        List<Ad> affectedAds = adRepository.findAllByCategoryId(source.getId());
        int movedAdsCount = adRepository.reassignCategories(targetSubcategory.getId(), source.getId());
        for (Ad ad : affectedAds) {
            outboxService.saveEvent(
                    OutboxEventType.AD_CATEGORY_CHANGED.aggregateType(),
                    String.valueOf(ad.getId()),
                    OutboxEventType.AD_CATEGORY_CHANGED.eventType(),
                    new AdCategoryChangedEvent(
                            ad.getId(),
                            ad.getAuthor().getId(),
                            source.getId(),
                            targetSubcategory.getId()
                    )
            );
        }
        categoryRepository.deleteById(sourceSubcategoryId); 
        log.info("category subcategory-replacement finished: sourceSubcategoryId={} movedAds={} targetSubcategoryId={}",
                sourceSubcategoryId, movedAdsCount, targetSubcategory.getId());
        return new CategoryChangeAndDeleteResultDto(sourceSubcategoryId, targetSubcategory.getId(), movedAdsCount);
    }

    public Category requireActiveSubcategory(Long sourceCategoryId, Long categoryId) {
        Category category = getEntityById(categoryId);
        if (category.getParent() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Объявление можно привязать только к подкатегории");
        }
        if (sourceCategoryId != null && sourceCategoryId.equals(categoryId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Нельзя переносить объявления в ту же категорию");
        }
        if (category.getStatus() != CategoryStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Категория временно недоступна для новых объявлений");
        }
        return category;
    }

    private List<Long> collectAffectedCategoryIds(Category source) {
        if (source.getParent() != null) {
            return List.of(source.getId());
        }
        List<Long> subcategoryIds = categoryRepository.findByParentId(source.getId()).stream()
                .map(Category::getId)
                .toList();
        return Stream.concat(Stream.of(source.getId()), subcategoryIds.stream()).toList();
    }

    private void setParent(Category category, Long parentId, Long categoryId, boolean allowNullParent) {
        if (parentId == null) {
            if (!allowNullParent && category.getParent() != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Нельзя сделать подкатегорию корневой через обновление");
            }
            return;
        }

        if (categoryId != null && categoryId.equals(parentId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Категория не может быть родителем самой себе");
        }

        Category parentCat = getEntityById(parentId);
        if (parentCat.getParent() != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "В качестве родительской можно указать только корневую категорию");
        }
        category.setParent(parentCat);
    }
}


