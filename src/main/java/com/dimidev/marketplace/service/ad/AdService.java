package com.dimidev.marketplace.service.ad;

import com.dimidev.marketplace.dto.ad.AdCreateUpdateDto;
import com.dimidev.marketplace.dto.ad.AdConditionParamDto;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.dto.ad.AdStatusParamDto;
import org.springframework.data.web.PagedModel;
import com.dimidev.marketplace.event.AdPriceChangedEvent;
import com.dimidev.marketplace.event.UserPointsAwardedEvent;
import com.dimidev.marketplace.event.UserDeletedEvent;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.ImageUploadException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.AdMapper;
import com.dimidev.marketplace.mapper.AdQueryParamMapper;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Image;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.repository.FavoriteAdRepository;
import com.dimidev.marketplace.service.category.CategoryService;
import com.dimidev.marketplace.service.leaderboard.LeaderboardActionType;
import com.dimidev.marketplace.service.outbox.OutboxEventType;
import com.dimidev.marketplace.service.outbox.OutboxService;
import com.dimidev.marketplace.service.recommendation.AdViewTrackingService;
import com.dimidev.marketplace.service.user.CurrentUserService;
import com.dimidev.marketplace.service.user.ResourceOwnershipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.dimidev.marketplace.repository.AdSpecification.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdService {

    private final AdQueryParamMapper adQueryParamMapper;
    private final AdMapper adMapper;
    private final CurrentUserService currentUserService;
    private final ResourceOwnershipService resourceOwnershipService;
    private final CategoryService categoryService;
    private final AdRepository adRepository;
    private final AdImageService adImageService;
    private final FavoriteAdRepository favoriteAdRepository;
    private final OutboxService outboxService;
    private final AdViewTrackingService adViewTrackingService;

    @Transactional
    public AdDto create(AdCreateUpdateDto dto, List<MultipartFile> images) {
        int uploadedImages = images != null ? images.size() : 0;
        if (images != null && images.size() > 10) {
            log.warn("ad create rejected: imagesCount={} exceeds limit=10", images.size());
            throw new ImageUploadException("Количество фото не должно превышать 10");
        }
        Ad ad = adMapper.toModel(dto);
        ad.setAuthor(currentUserService.getRequiredUser());
        ad.setCategory(categoryService.requireActiveSubcategory(null, dto.categoryId()));
        ad.setStatus(Status.ACTIVE);
        ad = adRepository.save(ad);
        outboxService.saveEvent(
                OutboxEventType.USER_POINTS_AWARDED.aggregateType(),
                String.valueOf(ad.getAuthor().getId()),
                OutboxEventType.USER_POINTS_AWARDED.eventType(),
                new UserPointsAwardedEvent(
                        ad.getAuthor().getId(),
                        LeaderboardActionType.AD_CREATED.points()
                )
        );
        adImageService.uploadImages(ad, images);
        AdDto result = adImageService.toDtoWithPublicImageUrls(getEntityById(ad.getId()));
        log.info("ad created: adId={} authorId={} categoryId={}", ad.getId(), ad.getAuthor().getId(), dto.categoryId());
        return result;
    }

    @Transactional
    public AdDto update(Long id, AdCreateUpdateDto dto, List<Long> deleteImageIds, List<MultipartFile> images) {
        Ad ad = getEntityById(id);
        resourceOwnershipService.requireOwnerOfAd(ad);
        ad.setImages(ad.getImages() == null ? new ArrayList<>() : ad.getImages());
        List<Image> adImages = ad.getImages();
        Set<Long> deleteIds = deleteImageIds == null
                ? Set.of()
                : deleteImageIds.stream()
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
        int deletableCount = (int) adImages.stream()
                .map(Image::getId)
                .filter(imgId -> imgId != null && deleteIds.contains(imgId))
                .count();
        if (adImages.size() - deletableCount + (images != null ? images.size() : 0) > 10) {
            throw new ImageUploadException("Количество фото не должно превышать 10");
        }
        ad.setTitle(dto.title());
        Category category = categoryService.requireActiveSubcategory(null, dto.categoryId());
        ad.setCategory(category);
        ad.setDescription(dto.description());
        BigDecimal oldPrice = ad.getPrice();
        ad.setPrice(dto.price());
        ad.setCondition(dto.condition());
        if (!deleteIds.isEmpty()) {
            List<Image> imagesToDelete = adImages.stream()
                    .filter(img -> img.getId() != null && deleteIds.contains(img.getId()))
                    .toList();
            for (Image img : imagesToDelete) {
                adImageService.deleteStoredImage(img);
            }
            adImages.removeIf(img -> img.getId() != null && deleteIds.contains(img.getId()));
        }
        adImageService.uploadImages(ad, images);
        if (oldPrice != null && dto.price() != null && oldPrice.compareTo(dto.price()) != 0) {
            outboxService.saveEvent(
                    OutboxEventType.AD_PRICE_CHANGED.aggregateType(),
                    String.valueOf(ad.getId()),
                    OutboxEventType.AD_PRICE_CHANGED.eventType(),
                    new AdPriceChangedEvent(
                            ad.getId(),
                            oldPrice,
                            dto.price(),
                            favoriteAdRepository.findUserIdsByAdId(ad.getId())
                    )
            );
        }
        AdDto result = adImageService.toDtoWithPublicImageUrls(getEntityById(id));
        log.info("ad updated: adId={} deletedImages={} uploadedImages={}",
                id, deleteIds.size(), images != null ? images.size() : 0);
        return result;
    }

    public AdDto getById(Long id) {
        Ad ad = getEntityById(id);
        currentUserService.getCurrentUserId().ifPresent(userId -> adViewTrackingService.trackAdView(userId, ad));
        return adImageService.toDtoWithPublicImageUrls(ad);
    }

    public PagedModel<AdDto> getAll(List<Long> categoryIds,
                                    BigDecimal priceFrom,
                                    BigDecimal priceTo,
                                    AdConditionParamDto condition,
                                    String query,
                                    int page,
                                    int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Condition modelCondition = adQueryParamMapper.toModel(condition);
        if (query != null && !query.isBlank()) {
            var adsPage = adRepository.searchWithFts(
                    (categoryIds == null || categoryIds.isEmpty()) ? null : categoryIds,
                    priceFrom,
                    priceTo,
                    modelCondition != null ? modelCondition.name() : null,
                    query,
                    pageable
            );
            return toPageResponse(adsPage);
        }

        Specification<Ad> spec = Specification
                .where(hasStatuses(List.of(Status.ACTIVE)))
                .and(hasCategoryIds(categoryIds))
                .and(priceGreaterThanOrEqual(priceFrom))
                .and(priceLessThanOrEqual(priceTo))
                .and(hasCondition(modelCondition));
        return toPageResponse(adRepository.findAll(spec, pageable));
    }

    public PagedModel<AdDto> getAllByUserId(Long id,
                                            List<Long> categoryIds,
                                            BigDecimal priceFrom,
                                            BigDecimal priceTo,
                                            AdConditionParamDto condition,
                                            List<AdStatusParamDto> statuses,
                                            int page,
                                            int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Condition modelCondition = adQueryParamMapper.toModel(condition);
        List<Status> modelStatuses = statuses == null
                ? null
                : statuses.stream()
                .filter(Objects::nonNull)
                .map(adQueryParamMapper::toModel)
                .toList();
        Specification<Ad> spec = Specification
                .where(hasUserId(id))
                .and(hasCategoryIds(categoryIds))
                .and(priceGreaterThanOrEqual(priceFrom))
                .and(priceLessThanOrEqual(priceTo))
                .and(hasCondition(modelCondition))
                .and(hasStatuses(modelStatuses));
        return toPageResponse(adRepository.findAll(spec, pageable));
    }

    private PagedModel<AdDto> toPageResponse(org.springframework.data.domain.Page<Ad> page) {
        return new PagedModel<>(page.map(adImageService::toDtoWithPublicImageUrls));
    }

    @Transactional
    public void deleteById(Long id) {
        Ad ad = getEntityById(id);
        resourceOwnershipService.requireOwnerOfAd(ad);
        adImageService.deleteImagesFromStorage(ad.getImages());
        adRepository.deleteById(id);
        log.info("ad deleted: adId={}", id);
    }

    @Transactional
    public AdDto updateStatus(Long id, Status status) {
        Ad ad = getEntityById(id);
        resourceOwnershipService.requireOwnerOfAd(ad);
        if (status != Status.ACTIVE && status != Status.INACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Допустимые статусы для объявления: ACTIVE или INACTIVE");
        }
        ad.setStatus(status);
        log.info("ad status updated: adId={} status={}", id, status);
        return adImageService.toDtoWithPublicImageUrls(ad);
    }

    // Нужен для чистки object storage.
    @Transactional
    public void deleteAllByAuthorId(Long id) {
        List<Ad> ads = adRepository.findAllByAuthorId(id);
        if (ads == null || ads.isEmpty()) {
            return;
        }
        for (Ad ad : ads) {
            adImageService.deleteImagesFromStorage(ad.getImages());
        }
        adRepository.deleteAllByAuthorId(id);
        log.info("ad bulk deleted: authorId={} count={}", id, ads.size());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT) // сейчас откат удаления ad не откатит удаление юзера
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Async
    public void onUserDelete(UserDeletedEvent event) {
        deleteAllByAuthorId(event.userId());
    }

    public Ad getEntityById(Long id) {
        return adRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Объявление с id= " + id + " не найдено"));
    }

}


