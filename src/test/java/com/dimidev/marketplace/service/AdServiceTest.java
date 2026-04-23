package com.dimidev.marketplace.service;

import com.dimidev.marketplace.service.ad.*;
import com.dimidev.marketplace.service.comment.*;
import com.dimidev.marketplace.service.category.*;
import com.dimidev.marketplace.service.leaderboard.*;
import com.dimidev.marketplace.service.notification.*;
import com.dimidev.marketplace.service.outbox.*;
import com.dimidev.marketplace.service.storage.*;
import com.dimidev.marketplace.service.user.*;
import com.dimidev.marketplace.dto.ad.AdCreateUpdateDto;
import com.dimidev.marketplace.dto.ad.AdConditionParamDto;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.dto.ad.AdStatusParamDto;
import org.springframework.data.web.PagedModel;
import com.dimidev.marketplace.dto.image.ImageDto;
import com.dimidev.marketplace.event.UserDeletedEvent;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.exception.ImageUploadException;
import com.dimidev.marketplace.exception.NotFoundException;
import com.dimidev.marketplace.mapper.AdMapper;
import com.dimidev.marketplace.mapper.AdQueryParamMapper;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Image;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.AdImageRepository;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.time.TimeZones;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdServiceTest {

    @Mock
    private AdQueryParamMapper adQueryParamMapper;
    @Mock
    private AdMapper adMapper;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private ResourceOwnershipService resourceOwnershipService;
    @Mock
    private CategoryService categoryService;
    @Mock
    private StorageService storageService;
    @Mock
    private AdRepository adRepository;
    @Mock
    private AdImageRepository adImageRepository;
    @Mock
    private OutboxService outboxService;

    @InjectMocks
    private AdService adService;

    @BeforeEach
    void stubAdQueryParamMapperAndAdImageService() throws Exception {
        AdQueryParamMapper real = Mappers.getMapper(AdQueryParamMapper.class);
        lenient().when(adQueryParamMapper.toModel(nullable(AdConditionParamDto.class)))
                .thenAnswer(invocation -> real.toModel((AdConditionParamDto) invocation.getArgument(0)));
        lenient().when(adQueryParamMapper.toModel(nullable(AdStatusParamDto.class)))
                .thenAnswer(invocation -> real.toModel((AdStatusParamDto) invocation.getArgument(0)));

        AdImageService adImageSvc = new AdImageService(storageService, adImageRepository, adMapper);
        Field adImageField = AdService.class.getDeclaredField("adImageService");
        adImageField.setAccessible(true);
        adImageField.set(adService, adImageSvc);
    }

    private static AdCreateUpdateDto sampleCreateDto() {
        return new AdCreateUpdateDto("Title", 3L, "Desc", BigDecimal.TEN, Condition.NEW);
    }

    private static AdDto adDtoListMappingStub() {
        ZonedDateTime now = TimeZones.nowMoscowZoned();
        return new AdDto(1L, "t", 2L, 3L, "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE, now, null);
    }

    @Test
    @DisplayName("create throws when more than 10 images are attached")
    void givenMoreThanTenImageFiles_whenCreate_thenThrowsImageUpload() {
        //given
        List<MultipartFile> files = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            files.add(new MockMultipartFile("f", "a.jpg", "image/jpeg", "x".getBytes()));
        }

        //when
        //then
        assertThatThrownBy(() -> adService.create(sampleCreateDto(), files))
                .isInstanceOf(ImageUploadException.class);
    }

    @Test
    @DisplayName("create saves ad with ACTIVE status and returns DTO")
    void givenValidCreateRequest_whenCreate_thenSavesActiveAdAndReturnsDto() {
        //given
        AdCreateUpdateDto dto = sampleCreateDto();
        Ad model = DataUtils.newAd(null, null, "Title", "Desc", BigDecimal.TEN, Condition.NEW, null);
        given(adMapper.toModel(dto)).willReturn(model);
        User author = DataUtils.getJohnDoeTransient();
        author.setId(7L);
        given(currentUserService.getRequiredUser()).willReturn(author);
        Category category = DataUtils.newCategory(3L, "Category");
        category.setParent(DataUtils.newCategory(1L, "Parent"));
        given(categoryService.requireActiveSubcategory(null, 3L)).willReturn(category);
        given(adRepository.save(model)).willAnswer(inv -> {
            Ad a = inv.getArgument(0);
            a.setId(100L);
            a.setAuthor(author);
            a.setCategory(category);
            return a;
        });
        ZonedDateTime createdAt = TimeZones.nowMoscowZoned();
        AdDto mapped = new AdDto(100L, "Title", 7L, 3L, "Desc", BigDecimal.TEN, Condition.NEW, Status.ACTIVE,
                createdAt, null);
        given(adRepository.findById(100L)).willReturn(Optional.of(model));
        given(adMapper.toDto(model)).willReturn(mapped);

        //when
        AdDto result = adService.create(dto, null);

        //then
        assertThat(result.id()).isEqualTo(100L);
        assertThat(model.getStatus()).isEqualTo(Status.ACTIVE);
    }

    @Test
    @DisplayName("create throws when category is parent")
    void givenParentCategory_whenCreate_thenThrowsApiException() {
        //given
        AdCreateUpdateDto dto = sampleCreateDto();
        Ad model = DataUtils.newAd(null, null, "Title", "Desc", BigDecimal.TEN, Condition.NEW, null);
        given(adMapper.toModel(dto)).willReturn(model);
        User author = DataUtils.getJohnDoeTransient();
        author.setId(7L);
        given(currentUserService.getRequiredUser()).willReturn(author);
        given(categoryService.requireActiveSubcategory(null, 3L))
                .willThrow(new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST,
                        "Объявление можно привязать только к подкатегории"));

        //when
        //then
        assertThatThrownBy(() -> adService.create(dto, null))
                .isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("getEntityById throws NotFoundException when ad is missing")
    void givenAdMissing_whenGetEntityById_thenThrowsNotFound() {
        //given
        given(adRepository.findById(1L)).willReturn(Optional.empty());

        //when
        //then
        assertThatThrownBy(() -> adService.getEntityById(1L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("getById enriches image URLs from storage")
    void givenAdWithImages_whenGetById_thenEnrichesImageUrls() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.USED, Status.ACTIVE);
        ad.setId(1L);
        Image img = DataUtils.newImage(ad, "k.jpg", 0);
        img.setId(9L);
        ad.setImages(List.of(img));
        given(adRepository.findById(1L)).willReturn(Optional.of(ad));
        ZonedDateTime now = TimeZones.nowMoscowZoned();
        AdDto raw = new AdDto(1L, "t", 2L, 3L, "d", BigDecimal.ONE, Condition.USED, Status.ACTIVE, now,
                List.of(new ImageDto(9L, null, 0)));
        given(adMapper.toDto(ad)).willReturn(raw);
        given(storageService.getPublicUrl("k.jpg")).willReturn("http://pub/k.jpg");

        //when
        AdDto dto = adService.getById(1L);

        //then
        assertThat(dto.images().getFirst().url()).isEqualTo("http://pub/k.jpg");
    }

    @Test
    @DisplayName("getAll uses full-text search when query is non-blank")
    void givenNonBlankSearchQuery_whenGetAll_thenUsesFullTextSearch() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        given(adRepository.searchWithFts(any(), any(), any(), any(), eq("phone"), any(Pageable.class)))
                .willReturn(new org.springframework.data.domain.PageImpl<>(List.of(ad)));
        given(adMapper.toDto(ad)).willReturn(adDtoListMappingStub());

        //when
        PagedModel<AdDto> page = adService.getAll(null, null, null, null, "phone", 0, 20);

        //then
        assertThat(page.getContent()).hasSize(1);
        verify(adRepository).searchWithFts(any(), any(), any(), any(), eq("phone"), any(Pageable.class));
        verify(adRepository, never()).findAll(ArgumentMatchers.<Specification<Ad>>any(), any(Pageable.class));
    }

    @Test
    @DisplayName("getAll uses JPA specification when query is blank")
    void givenBlankSearchQuery_whenGetAll_thenUsesSpecification() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        given(adRepository.findAll(ArgumentMatchers.<Specification<Ad>>any(), any(Pageable.class))).willReturn(new org.springframework.data.domain.PageImpl<>(List.of(ad)));
        given(adMapper.toDto(ad)).willReturn(adDtoListMappingStub());

        //when
        PagedModel<AdDto> page = adService.getAll(null, null, null, null, "   ", 0, 20);

        //then
        assertThat(page.getContent()).hasSize(1);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Ad>>any(), any(Pageable.class));
        verify(adRepository, never()).searchWithFts(any(), any(), any(), any(), any(), any(Pageable.class));
    }

    @Test
    @DisplayName("getAllByUserId filters by user via specification")
    void givenAuthorIdFilter_whenGetAllByUserId_thenReturnsMappedAds() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        given(adRepository.findAll(ArgumentMatchers.<Specification<Ad>>any(), any(Pageable.class))).willReturn(new org.springframework.data.domain.PageImpl<>(List.of(ad)));
        given(adMapper.toDto(ad)).willReturn(adDtoListMappingStub());

        //when
        PagedModel<AdDto> page = adService.getAllByUserId(5L, null, null, null, null, null, 0, 20);

        //then
        assertThat(page.getContent()).hasSize(1);
    }

    @Test
    @DisplayName("update throws when resulting image count would exceed 10")
    void givenTenExistingImagesAndNewUpload_whenUpdate_thenThrowsImageUpload() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        ad.setId(1L);
        List<Image> imgs = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            Image im = DataUtils.newImage(ad, "img" + i + ".jpg", i);
            im.setId((long) i);
            imgs.add(im);
        }
        ad.setImages(imgs);
        given(adRepository.findById(1L)).willReturn(Optional.of(ad));
        willDoNothing().given(resourceOwnershipService).requireOwnerOfAd(ad);
        List<MultipartFile> newImages = List.of(
                new MockMultipartFile("a", "a.jpg", "image/jpeg", "x".getBytes()));

        //when
        //then
        assertThatThrownBy(() -> adService.update(1L, sampleCreateDto(), null, newImages))
                .isInstanceOf(ImageUploadException.class);
    }

    @Test
    @DisplayName("deleteById requires ownership and deletes ad")
    void givenAdAndOwner_whenDeleteById_thenDeletes() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        ad.setId(3L);
        ad.setImages(null);
        given(adRepository.findById(3L)).willReturn(Optional.of(ad));
        willDoNothing().given(resourceOwnershipService).requireOwnerOfAd(ad);

        //when
        adService.deleteById(3L);

        //then
        verify(adRepository).deleteById(3L);
    }

    @Test
    @DisplayName("deleteAllByAuthorId returns without repository bulk delete when no ads")
    void givenNoAdsForAuthor_whenDeleteAllByAuthorId_thenSkipsBulkDelete() {
        //given
        given(adRepository.findAllByAuthorId(9L)).willReturn(Collections.emptyList());

        //when
        adService.deleteAllByAuthorId(9L);

        //then
        verify(adRepository, never()).deleteAllByAuthorId(any());
    }

    @Test
    @DisplayName("deleteAllByAuthorId removes objects from storage then bulk deletes")
    void givenAdsWithImages_whenDeleteAllByAuthorId_thenRemovesFromStorageAndBulkDeletes() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        Image img = DataUtils.newImage(ad, "obj.jpg", 0);
        ad.setImages(List.of(img));
        given(adRepository.findAllByAuthorId(2L)).willReturn(List.of(ad));

        //when
        adService.deleteAllByAuthorId(2L);

        //then
        verify(storageService).removeObject("obj.jpg");
        verify(adRepository).deleteAllByAuthorId(2L);
    }

    @Test
    @DisplayName("updateStatus sets requested status for owner ad and returns dto")
    void givenOwnerAdAndAllowedStatus_whenUpdateStatus_thenSetsStatusAndReturnsMappedDto() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        ad.setId(10L);
        given(adRepository.findById(10L)).willReturn(Optional.of(ad));
        willDoNothing().given(resourceOwnershipService).requireOwnerOfAd(ad);
        ZonedDateTime now = TimeZones.nowMoscowZoned();
        AdDto mapped = new AdDto(10L, "t", 2L, 3L, "d", BigDecimal.ONE, Condition.NEW, Status.INACTIVE, now, null);
        given(adMapper.toDto(ad)).willReturn(mapped);

        //when
        AdDto result = adService.updateStatus(10L, Status.INACTIVE);

        //then
        assertThat(ad.getStatus()).isEqualTo(Status.INACTIVE);
        assertThat(result.status()).isEqualTo(Status.INACTIVE);
        verify(resourceOwnershipService).requireOwnerOfAd(ad);
    }

    @Test
    @DisplayName("onUserDelete removes author ads from storage and bulk deletes by author id")
    void givenUserDeletedEventWithAuthorAds_whenOnUserDelete_thenRemovesImagesAndDeletesByAuthor() {
        //given
        Ad ad = DataUtils.newAd(null, null, "t", "d", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        Image img = DataUtils.newImage(ad, "a.jpg", 0);
        ad.setImages(List.of(img));
        given(adRepository.findAllByAuthorId(4L)).willReturn(List.of(ad));

        //when
        adService.onUserDelete(new UserDeletedEvent(4L));

        //then
        verify(storageService).removeObject("a.jpg");
        verify(adRepository).deleteAllByAuthorId(4L);
    }
}
