package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.Ad;
import com.dimidev.marketplace.model.Category;
import com.dimidev.marketplace.model.Condition;
import com.dimidev.marketplace.model.Image;
import com.dimidev.marketplace.model.Status;
import com.dimidev.marketplace.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static com.dimidev.marketplace.util.DataUtils.newAd;
import static com.dimidev.marketplace.util.DataUtils.newImage;
import static com.dimidev.marketplace.util.DataUtils.newRootCategory;
import static com.dimidev.marketplace.util.DataUtils.newUser;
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
        User author = userRepository.save(newUser("seller@example.com", "kc-seller-img"));
        Category category = categoryRepository.save(newRootCategory("Ads"));
        Ad ad = adRepository.save(newAd(author, category, "Phone", "описание телефона", BigDecimal.valueOf(100),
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
        User author = userRepository.save(newUser("img-del@example.com", "kc-img-del"));
        Category category = categoryRepository.save(newRootCategory("ImgDel"));
        Ad ad = adRepository.save(newAd(author, category, "Listing", "описание", BigDecimal.valueOf(50),
                Condition.NEW, Status.ACTIVE));
        Image saved = adImageRepository.save(newImage(ad, "to-delete.png", 0));

        //when
        adImageRepository.deleteById(saved.getId());

        //then
        assertThat(adImageRepository.findById(saved.getId())).isEmpty();
    }
}
