package com.dimidev.marketplace.service.ad;

import com.dimidev.marketplace.dto.ad.AdCreateUpdateDto;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.dto.image.ImageDto;
import com.dimidev.marketplace.event.AdPriceChangedEvent;
import com.dimidev.marketplace.event.UserPointsAwardedEvent;
import com.dimidev.marketplace.event.UserDeletedEvent;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.ImageUploadException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.AdMapper;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Image;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.repository.AdImageRepository;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.repository.FavoriteAdRepository;
import com.dimidev.marketplace.service.category.CategoryService;
import com.dimidev.marketplace.service.leaderboard.LeaderboardActionType;
import com.dimidev.marketplace.service.outbox.OutboxService;
import com.dimidev.marketplace.service.recommendation.AdViewTrackingService;
import com.dimidev.marketplace.service.storage.StorageService;
import com.dimidev.marketplace.service.user.CurrentUserService;
import com.dimidev.marketplace.service.user.ResourceOwnershipService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    private final AdMapper adMapper;
    private final CurrentUserService currentUserService;
    private final ResourceOwnershipService resourceOwnershipService;
    private final CategoryService categoryService;
    private final StorageService storageService;
    private final AdRepository adRepository;
    private final AdImageRepository adImageRepository;
    private final FavoriteAdRepository favoriteAdRepository;
    private final OutboxService outboxService;
    private final AdViewTrackingService adViewTrackingService;

    @Transactional
    public AdDto create(AdCreateUpdateDto dto, List<MultipartFile> images) {
        if (images != null && images.size() > 10) {
            throw new ImageUploadException("Количество фото не должно превышать 10");
        }
        Ad ad = adMapper.toModel(dto);
        ad.setAuthor(currentUserService.getRequiredUser());
        Category category = categoryService.requireActiveSubcategory(null, dto.categoryId());
        ad.setCategory(category);
        ad.setStatus(Status.ACTIVE);
        ad = adRepository.save(ad);
        outboxService.saveEvent(
                "USER",
                String.valueOf(ad.getAuthor().getId()),
                "USER_POINTS_AWARDED",
                new UserPointsAwardedEvent(
                        ad.getAuthor().getId(),
                        LeaderboardActionType.AD_CREATED.points()
                )
        );
        uploadImages(ad, images);
        AdDto result = enrichImageUrls(adMapper.toDto(getEntityById(ad.getId())));
        log.info("ad created: adId={} authorId={} categoryId={}", ad.getId(), ad.getAuthor().getId(), dto.categoryId());
        return result;
    }

    @Transactional
    public AdDto update(Long id, AdCreateUpdateDto dto, List<Long> deleteImageIds, List<MultipartFile> images) {
        Ad ad = getEntityById(id);
        resourceOwnershipService.requireOwnerOfAd(ad);
        List<Image> adImages = getAdImages(ad);
        Set<Long> deleteIds = deleteImageIds == null
                ? Set.of()
                : deleteImageIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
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
                storageService.removeObject(img.getFileName());
                adImageRepository.deleteById(img.getId());
            }
            adImages.removeIf(img -> img.getId() != null && deleteIds.contains(img.getId()));
        }
        uploadImages(ad, images);
        if (oldPrice != null && dto.price() != null && oldPrice.compareTo(dto.price()) != 0) {
            outboxService.saveEvent(
                    "AD",
                    String.valueOf(ad.getId()),
                    "AD_PRICE_CHANGED",
                    new AdPriceChangedEvent(
                            ad.getId(),
                            oldPrice,
                            dto.price(),
                            favoriteAdRepository.findUserIdsByAdId(ad.getId())
                    )
            );
        }
        AdDto result = enrichImageUrls(adMapper.toDto(getEntityById(id)));
        log.info("ad updated: adId={} deletedImages={} uploadedImages={}",
                id, deleteIds.size(), images != null ? images.size() : 0);
        return result;
    }

    public AdDto getById(Long id) {
        Ad ad = getEntityById(id);
        currentUserService.getCurrentUserId().ifPresent(userId -> adViewTrackingService.trackAdView(userId, ad));
        return enrichImageUrls(adMapper.toDto(ad));
    }

    public List<AdDto> getAll(List<Long> categoryIds,
                              BigDecimal priceFrom,
                              BigDecimal priceTo,
                              Condition condition,
                              String query) {
        if (query != null && !query.isBlank()) {
            List<Ad> ads = adRepository.searchWithFts(
                    (categoryIds == null || categoryIds.isEmpty()) ? null : categoryIds,
                    priceFrom,
                    priceTo,
                    condition != null ? condition.name() : null,
                    query
            );
            return adMapper.toListDto(ads).stream()
                    .map(this::enrichImageUrls)
                    .toList();
        }

        Specification<Ad> spec = Specification
                .where(hasStatuses(List.of(Status.ACTIVE)))
                .and(hasCategoryIds(categoryIds))
                .and(priceGreaterThanOrEqual(priceFrom))
                .and(priceLessThanOrEqual(priceTo))
                .and(hasCondition(condition));
        return adMapper.toListDto(adRepository.findAll(spec)).stream()
                .map(this::enrichImageUrls)
                .toList();
    }

    public List<AdDto> getAllByUserId(Long id,
                                      List<Long> categoryIds,
                                      BigDecimal priceFrom,
                                      BigDecimal priceTo,
                                      Condition condition,
                                      List<Status> statuses) {
        Specification<Ad> spec = Specification
                .where(hasUserId(id))
                .and(hasCategoryIds(categoryIds))
                .and(priceGreaterThanOrEqual(priceFrom))
                .and(priceLessThanOrEqual(priceTo))
                .and(hasCondition(condition))
                .and(hasStatuses(statuses));
        return adMapper.toListDto(adRepository.findAll(spec)).stream()
                .map(this::enrichImageUrls)
                .toList();
    }

    @Transactional
    public void deleteById(Long id) {
        Ad ad = getEntityById(id);
        resourceOwnershipService.requireOwnerOfAd(ad);
        deleteImages(ad.getImages());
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
        return enrichImageUrls(adMapper.toDto(ad));
    }

    // Нужен для чистки object storage.
    @Transactional
    public void deleteAllByAuthorId(Long id) {
        List<Ad> ads = adRepository.findAllByAuthorId(id);
        if (ads == null || ads.isEmpty()) {
            return;
        }
        for (Ad ad : ads) {
            deleteImages(ad.getImages());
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

    private void uploadImages(Ad ad, List<MultipartFile> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        List<Image> adImages = getAdImages(ad);
        int nextPosition = adImages.stream()
                .mapToInt(Image::getPosition)
                .max()
                .orElse(-1) + 1;
        for (MultipartFile file : images) {
            String key = storageService.upload(file);
            Image image = new Image();
            image.setAd(ad);
            image.setFileName(key);
            image.setPosition(nextPosition++);
            adImageRepository.save(image);
            adImages.add(image);
        }
        ad.setImages(adImages);
    }

    private AdDto enrichImageUrls(AdDto dto) {
        if (dto.images() == null) {
            return dto;
        }
        List<ImageDto> imagesWithUrls = dto.images().stream()
                .map(image -> {
                    String fileName = image.fileName();
                    if (fileName == null) {
                        return image;
                    }
                    return new ImageDto(image.id(), fileName, storageService.getPublicUrl(fileName), image.position());
                })
                .toList();
        return new AdDto(
                dto.id(),
                dto.title(),
                dto.authorId(),
                dto.categoryId(),
                dto.description(),
                dto.price(),
                dto.condition(),
                dto.status(),
                dto.createdAt(),
                imagesWithUrls
        );
    }

    private void deleteImages(List<Image> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        images.forEach(image -> storageService.removeObject(image.getFileName()));
        log.info("minio objects removed: count={}", images.size());
    }

    private List<Image> getAdImages(Ad ad) {
        if (ad.getImages() == null) {
            ad.setImages(new ArrayList<>());
        }
        return ad.getImages();
    }
}


