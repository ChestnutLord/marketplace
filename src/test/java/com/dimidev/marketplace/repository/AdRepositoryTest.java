package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.model.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;

import static com.dimidev.marketplace.util.DataUtils.getJaneRoeTransient;
import static com.dimidev.marketplace.util.DataUtils.getJohnDoeTransient;
import static com.dimidev.marketplace.util.DataUtils.newAd;
import static com.dimidev.marketplace.util.DataUtils.newRootCategory;
import static org.assertj.core.api.Assertions.assertThat;

class AdRepositoryTest extends AbstractRepositoryIntegrationTest {

    @Autowired
    private AdRepository adRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    @DisplayName("findAllByAuthorId returns only ads for that author")
    void givenAdsFromTwoAuthors_whenFindAllByAuthorId_thenReturnsOnlyMatchingAds() {
        //given
        User author = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("General"));
        User b = userRepository.save(getJaneRoeTransient());
        Ad adForA = adRepository.save(
                newAd(author, category, "A1", "описание один", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        adRepository.save(newAd(b, category, "B1", "описание два", BigDecimal.ONE, Condition.USED,
                Status.ACTIVE));

        //when
        List<Ad> forA = adRepository.findAllByAuthorId(author.getId());

        //then
        assertThat(forA).extracting(Ad::getId).containsExactly(adForA.getId());
    }

    @Test
    @DisplayName("deleteAllByAuthorId removes only that author's ads")
    void givenAdsForTwoAuthors_whenDeleteAllByAuthorId_thenOtherAuthorAdsRemain() {
        //given
        User author = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("Items"));
        User b = userRepository.save(getJaneRoeTransient());
        adRepository.save(
                newAd(author, category, "Mine", "текст", BigDecimal.valueOf(5), Condition.NEW, Status.ACTIVE));
        Ad other = adRepository.save(
                newAd(b, category, "Other", "текст", BigDecimal.valueOf(7), Condition.USED, Status.ACTIVE));

        //when
        adRepository.deleteAllByAuthorId(author.getId());

        //then
        assertThat(adRepository.findAll()).extracting(Ad::getId).containsExactly(other.getId());
    }

    @Test
    @DisplayName("existsByIdAndAuthor_KeycloakSub is true when ad belongs to author")
    void givenAd_whenExistsByIdAndAuthorKeycloakSub_thenMatches() {
        //given
        User user = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("Cat"));
        Ad ad = adRepository.save(
                newAd(user, category, "Title", "описание", BigDecimal.valueOf(99), Condition.NEW, Status.ACTIVE));

        //when
        boolean ok = adRepository.existsByIdAndAuthor_KeycloakSub(ad.getId(), user.getKeycloakSub());

        //then
        assertThat(ok).isTrue();
    }

    @Test
    @DisplayName("existsByIdAndAuthor_KeycloakSub is false when keycloak sub does not match author")
    void givenAd_whenExistsByIdAndWrongKeycloakSub_thenFalse() {
        //given
        User user = userRepository.save(getJaneRoeTransient());
        Category category = categoryRepository.save(newRootCategory("X"));
        Ad ad = adRepository.save(newAd(user, category, "Ad", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));

        //when
        boolean ok = adRepository.existsByIdAndAuthor_KeycloakSub(ad.getId(), "kc-other");

        //then
        assertThat(ok).isFalse();
    }

    @Test
    @DisplayName("searchWithFts returns active ads matching Russian full-text query")
    void givenActiveAds_whenSearchWithFtsByKeyword_thenReturnsMatchingAds() {
        //given
        User author = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("Phones"));
        adRepository.save(newAd(author, category, "Смартфон Samsung", "Продаю телефон в отличном состоянии",
                BigDecimal.valueOf(10000), Condition.USED, Status.ACTIVE));
        adRepository.save(newAd(author, category, "Куртка", "Зимняя одежда, утеплённая, размер L",
                BigDecimal.valueOf(3000), Condition.NEW, Status.ACTIVE));

        //when
        List<Ad> hits = adRepository.searchWithFts(null, null, null, null, "телефон");

        //then
        assertThat(hits).hasSize(1);
        assertThat(hits.getFirst().getTitle()).contains("Смартфон");
    }

    @Test
    @DisplayName("searchWithFts filters by condition when other parameters are null")
    void givenAdsWithDifferentConditions_whenSearchWithFtsByCondition_thenOnlyMatchingReturned() {
        //given
        User author = userRepository.save(getJaneRoeTransient());
        Category category = categoryRepository.save(newRootCategory("Mixed"));
        adRepository.save(newAd(author, category, "Новый товар", "описание подробное", BigDecimal.valueOf(100),
                Condition.NEW, Status.ACTIVE));
        Ad used = adRepository.save(newAd(author, category, "Бу товар", "описание подробное",
                BigDecimal.valueOf(200), Condition.USED, Status.ACTIVE));

        //when
        List<Ad> hits = adRepository.searchWithFts(null, null, null, "USED", null);

        //then
        assertThat(hits).hasSize(1);
        assertThat(hits.getFirst().getId()).isEqualTo(used.getId());
    }

    @Test
    @DisplayName("searchWithFts filters by price range when query and category are null")
    void givenAdsWithDifferentPrices_whenSearchWithFtsByPriceRange_thenOnlyInRangeReturned() {
        //given
        User author = userRepository.save(getJaneRoeTransient());
        Category category = categoryRepository.save(newRootCategory("Priced"));
        Ad inRange = adRepository.save(
                newAd(author, category, "Дёшево", "описание", BigDecimal.valueOf(150), Condition.NEW,
                        Status.ACTIVE));
        adRepository.save(newAd(author, category, "Дорого", "описание", BigDecimal.valueOf(900), Condition.NEW,
                Status.ACTIVE));

        //when
        List<Ad> hits = adRepository.searchWithFts(
                null,
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(200),
                null,
                null);

        //then
        assertThat(hits).hasSize(1);
        assertThat(hits.getFirst().getId()).isEqualTo(inRange.getId());
    }

    @Test
    @DisplayName("searchWithFts excludes inactive ads")
    void givenInactiveAd_whenSearchWithFts_thenInactiveExcluded() {
        //given
        User author = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("Stuff"));
        adRepository.save(newAd(author, category, "Hidden item", "уникальное слово для поиска",
                BigDecimal.TEN, Condition.NEW, Status.INACTIVE));

        //when
        List<Ad> hits = adRepository.searchWithFts(null, null, null, null, "уникальное");

        //then
        assertThat(hits).isEmpty();
    }

    @Test
    @DisplayName("Delete removes ad and it is no longer findable by id")
    void givenSavedAd_whenDeleteById_thenAdIsRemoved() {
        //given
        User user = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("DelCat"));
        Ad saved = adRepository.save(
                newAd(user, category, "Удалить", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));

        //when
        adRepository.deleteById(saved.getId());

        //then
        assertThat(adRepository.findById(saved.getId())).isEmpty();
    }
}
