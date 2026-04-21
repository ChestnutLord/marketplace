package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Image;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.model.user.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static com.dimidev.marketplace.util.DataUtils.getJaneRoeTransient;
import static com.dimidev.marketplace.util.DataUtils.getJohnDoeTransient;
import static com.dimidev.marketplace.util.DataUtils.newAd;
import static com.dimidev.marketplace.util.DataUtils.newImage;
import static com.dimidev.marketplace.util.DataUtils.newRootCategory;
import static org.assertj.core.api.Assertions.assertThat;

class AdImageRepositoryTest extends AbstractRepositoryIntegrationTest {

    @Autowired
    private AdImageRepository adImageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AdRepository adRepository;

    @Test
    @DisplayName("Test save image for ad functionality")
    void givenImageLinkedToAd_whenSave_thenImageIsPersisted() {
        //given
        User user = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("Ads"));
        Ad ad = adRepository.save(newAd(user, category, "Phone", "описание телефона", BigDecimal.valueOf(100),
                Condition.NEW, Status.ACTIVE));
        Image image = newImage(ad, "photo-1.jpg", 0);

        //when
        Image saved = adImageRepository.save(image);

        //then
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getFileName()).isEqualTo("photo-1.jpg");
        assertThat(saved.getAd().getId()).isEqualTo(ad.getId());
    }

    @Test
    @DisplayName("Delete removes image from database")
    void givenSavedImage_whenDeleteById_thenImageIsRemoved() {
        //given
        User user = userRepository.save(getJaneRoeTransient());
        Category category = categoryRepository.save(newRootCategory("ImgDel"));
        Ad ad = adRepository.save(newAd(user, category, "Listing", "описание", BigDecimal.valueOf(50), Condition.NEW,
                Status.ACTIVE));
        Image saved = adImageRepository.save(newImage(ad, "to-delete.png", 0));

        //when
        adImageRepository.deleteById(saved.getId());

        //then
        assertThat(adImageRepository.findById(saved.getId())).isEmpty();
    }
}
