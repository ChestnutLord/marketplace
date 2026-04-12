package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.Ad;
import com.dimidev.marketplace.model.Category;
import com.dimidev.marketplace.model.Condition;
import com.dimidev.marketplace.model.Status;
import com.dimidev.marketplace.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;

import static com.dimidev.marketplace.util.DataUtils.newAd;
import static com.dimidev.marketplace.util.DataUtils.newRootCategory;
import static com.dimidev.marketplace.util.DataUtils.newUser;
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
        User a = userRepository.save(newUser("a@example.com", "kc-a"));
        User b = userRepository.save(newUser("b@example.com", "kc-b"));
        Category cat = categoryRepository.save(newRootCategory("General"));
        Ad adForA = adRepository.save(
                newAd(a, cat, "A1", "описание один", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        adRepository.save(newAd(b, cat, "B1", "описание два", BigDecimal.ONE, Condition.USED, Status.ACTIVE));

        //when
        List<Ad> forA = adRepository.findAllByAuthorId(a.getId());

        //then
        assertThat(forA).extracting(Ad::getId).containsExactly(adForA.getId());
    }

    @Test
    @DisplayName("deleteAllByAuthorId removes only that author's ads")
    void givenAdsForTwoAuthors_whenDeleteAllByAuthorId_thenOtherAuthorAdsRemain() {
        //given
        User a = userRepository.save(newUser("del-a@example.com", "kc-del-a"));
        User b = userRepository.save(newUser("del-b@example.com", "kc-del-b"));
        Category cat = categoryRepository.save(newRootCategory("Items"));
        adRepository.save(newAd(a, cat, "Mine", "текст", BigDecimal.valueOf(5), Condition.NEW, Status.ACTIVE));
        Ad other = adRepository.save(
                newAd(b, cat, "Other", "текст", BigDecimal.valueOf(7), Condition.USED, Status.ACTIVE));

        //when
        adRepository.deleteAllByAuthorId(a.getId());

        //then
        assertThat(adRepository.findAll()).extracting(Ad::getId).containsExactly(other.getId());
    }

    @Test
    @DisplayName("existsByIdAndAuthor_KeycloakSub is true when ad belongs to author")
    void givenAd_whenExistsByIdAndAuthorKeycloakSub_thenMatches() {
        //given
        User author = userRepository.save(newUser("owner@example.com", "kc-owner-ad"));
        Category cat = categoryRepository.save(newRootCategory("Cat"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Title", "описание", BigDecimal.valueOf(99), Condition.NEW, Status.ACTIVE));

        //when
        boolean ok = adRepository.existsByIdAndAuthor_KeycloakSub(ad.getId(), "kc-owner-ad");

        //then
        assertThat(ok).isTrue();
    }

    @Test
    @DisplayName("existsByIdAndAuthor_KeycloakSub is false when keycloak sub does not match author")
    void givenAd_whenExistsByIdAndWrongKeycloakSub_thenFalse() {
        //given
        User author = userRepository.save(newUser("real@example.com", "kc-real"));
        Category cat = categoryRepository.save(newRootCategory("X"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Ad", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));

        //when
        boolean ok = adRepository.existsByIdAndAuthor_KeycloakSub(ad.getId(), "kc-other");

        //then
        assertThat(ok).isFalse();
    }

    @Test
    @DisplayName("searchWithFts returns active ads matching Russian full-text query")
    void givenActiveAds_whenSearchWithFtsByKeyword_thenReturnsMatchingAds() {
        //given
        User u = userRepository.save(newUser("fts@example.com", "kc-fts"));
        Category cat = categoryRepository.save(newRootCategory("Phones"));
        adRepository.save(newAd(u, cat, "Смартфон Samsung", "Продаю телефон в отличном состоянии",
                BigDecimal.valueOf(10000), Condition.USED, Status.ACTIVE));
        adRepository.save(newAd(u, cat, "Куртка", "Зимняя одежда, утеплённая, размер L",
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
        User u = userRepository.save(newUser("cond@example.com", "kc-cond"));
        Category cat = categoryRepository.save(newRootCategory("Mixed"));
        adRepository.save(newAd(u, cat, "Новый товар", "описание подробное", BigDecimal.valueOf(100),
                Condition.NEW, Status.ACTIVE));
        Ad used = adRepository.save(newAd(u, cat, "Бу товар", "описание подробное", BigDecimal.valueOf(200),
                Condition.USED, Status.ACTIVE));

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
        User u = userRepository.save(newUser("price@example.com", "kc-price"));
        Category cat = categoryRepository.save(newRootCategory("Priced"));
        Ad inRange = adRepository.save(
                newAd(u, cat, "Дёшево", "описание", BigDecimal.valueOf(150), Condition.NEW, Status.ACTIVE));
        adRepository.save(newAd(u, cat, "Дорого", "описание", BigDecimal.valueOf(900), Condition.NEW, Status.ACTIVE));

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
        User u = userRepository.save(newUser("inactive@example.com", "kc-inactive"));
        Category cat = categoryRepository.save(newRootCategory("Stuff"));
        adRepository.save(newAd(u, cat, "Hidden item", "уникальное слово для поиска",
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
        User u = userRepository.save(newUser("ad-del@example.com", "kc-ad-del"));
        Category cat = categoryRepository.save(newRootCategory("DelCat"));
        Ad saved = adRepository.save(
                newAd(u, cat, "Удалить", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));

        //when
        adRepository.deleteById(saved.getId());

        //then
        assertThat(adRepository.findById(saved.getId())).isEmpty();
    }
}
