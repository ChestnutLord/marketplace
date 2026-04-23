package com.dimidev.marketplace.service;

import com.dimidev.marketplace.service.ad.*;
import com.dimidev.marketplace.service.comment.*;
import com.dimidev.marketplace.service.category.*;
import com.dimidev.marketplace.service.leaderboard.*;
import com.dimidev.marketplace.service.notification.*;
import com.dimidev.marketplace.service.outbox.*;
import com.dimidev.marketplace.service.storage.*;
import com.dimidev.marketplace.service.user.*;
import com.dimidev.marketplace.dto.ad.AdDto;
import org.springframework.data.web.PagedModel;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.FavoriteAd;
import com.dimidev.marketplace.model.ad.FavoriteAdId;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.FavoriteAdRepository;
import com.dimidev.marketplace.time.TimeZones;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class FavoriteAdServiceTest {

    @Mock
    private FavoriteAdRepository favoriteAdRepository;
    @Mock
    private UserService userService;
    @Mock
    private ResourceOwnershipService resourceOwnershipService;
    @Mock
    private AdService adService;

    @InjectMocks
    private FavoriteAdService favoriteAdService;

    @Test
    @DisplayName("addById creates favorite when pair does not exist")
    void givenMissingFavoritePair_whenAddById_thenSavesFavorite() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setId(5L);
        Ad ad = DataUtils.newAd(user, new Category(), "title", "desc", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        ad.setId(8L);
        given(userService.getEntityById(5L)).willReturn(user);
        given(adService.getEntityById(8L)).willReturn(ad);
        given(favoriteAdRepository.existsById(new FavoriteAdId(5L, 8L))).willReturn(false);

        //when
        favoriteAdService.addById(5L, 8L);

        //then
        verify(favoriteAdRepository).save(org.mockito.ArgumentMatchers.any(FavoriteAd.class));
    }

    @Test
    @DisplayName("addById is idempotent for existing pair")
    void givenExistingFavoritePair_whenAddById_thenSkipsSave() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setId(5L);
        Ad ad = DataUtils.newAd(user, new Category(), "title", "desc", BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        ad.setId(8L);
        FavoriteAdId favoriteAdId = new FavoriteAdId(5L, 8L);
        given(userService.getEntityById(5L)).willReturn(user);
        given(adService.getEntityById(8L)).willReturn(ad);
        given(favoriteAdRepository.existsById(favoriteAdId)).willReturn(true);

        //when
        favoriteAdService.addById(5L, 8L);

        //then
        verify(favoriteAdRepository, never()).save(org.mockito.ArgumentMatchers.any(FavoriteAd.class));
    }

    @Test
    @DisplayName("getAll returns ads by adService in descending favorite order")
    void givenUserFavorites_whenGetAll_thenReturnsAdsFromAdService() {
        //given
        User owner = DataUtils.getJohnDoeTransient();
        owner.setId(5L);
        User seller = DataUtils.getJaneRoeTransient();
        seller.setId(9L);
        Category category = DataUtils.newCategory(2L, "Transport");

        Ad firstAd = DataUtils.newAd(seller, category, "Bike", "desc", BigDecimal.TEN, Condition.USED, Status.ACTIVE);
        firstAd.setId(3L);
        Ad secondAd = DataUtils.newAd(seller, category, "Scooter", "desc", BigDecimal.ONE, Condition.NEW, Status.INACTIVE);
        secondAd.setId(4L);

        FavoriteAd firstFavorite = new FavoriteAd(new FavoriteAdId(5L, 3L), owner, firstAd, TimeZones.nowMoscowLocal());
        FavoriteAd secondFavorite = new FavoriteAd(new FavoriteAdId(5L, 4L), owner, secondAd, TimeZones.nowMoscowLocal().minusDays(1));
        given(userService.getEntityById(5L)).willReturn(owner);
        given(favoriteAdRepository.findAllByIdUserIdOrderByAddedAtDesc(org.mockito.ArgumentMatchers.eq(5L), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(firstFavorite, secondFavorite)));

        var now = TimeZones.nowMoscowZoned();
        given(adService.getById(3L)).willReturn(new AdDto(3L, "Bike", 9L, 2L, "desc",
                BigDecimal.TEN, Condition.USED, Status.ACTIVE, now, null));
        given(adService.getById(4L)).willReturn(new AdDto(4L, "Scooter", 9L, 2L, "desc",
                BigDecimal.ONE, Condition.NEW, Status.INACTIVE, now, null));

        //when
        PagedModel<AdDto> result = favoriteAdService.getAll(5L, 0, 20);

        //then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent().getFirst().id()).isEqualTo(3L);
        assertThat(result.getContent().get(1).id()).isEqualTo(4L);
        verify(adService).getById(3L);
        verify(adService).getById(4L);
    }

    @Test
    @DisplayName("deleteById removes pair when it exists")
    void givenExistingPair_whenDeleteById_thenDeletesFavorite() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setId(5L);
        FavoriteAdId favoriteAdId = new FavoriteAdId(5L, 8L);
        given(userService.getEntityById(5L)).willReturn(user);
        given(favoriteAdRepository.existsById(favoriteAdId)).willReturn(true);

        //when
        favoriteAdService.deleteById(5L, 8L);

        //then
        verify(favoriteAdRepository).deleteById(favoriteAdId);
    }
}
