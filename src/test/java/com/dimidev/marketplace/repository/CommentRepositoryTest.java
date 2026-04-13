package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.Ad;
import com.dimidev.marketplace.model.Category;
import com.dimidev.marketplace.model.Comment;
import com.dimidev.marketplace.model.Condition;
import com.dimidev.marketplace.model.Status;
import com.dimidev.marketplace.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static com.dimidev.marketplace.util.DataUtils.getJaneRoeTransient;
import static com.dimidev.marketplace.util.DataUtils.getJohnDoeTransient;
import static com.dimidev.marketplace.util.DataUtils.newAd;
import static com.dimidev.marketplace.util.DataUtils.newComment;
import static com.dimidev.marketplace.util.DataUtils.newRootCategory;
import static org.assertj.core.api.Assertions.assertThat;

class CommentRepositoryTest extends AbstractRepositoryIntegrationTest {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AdRepository adRepository;

    @Test
    @DisplayName("findByAdIdOrderByCreatedAtDesc returns newest comments first")
    void givenCommentsOnAd_whenFindByAdIdOrderByCreatedAtDesc_thenNewestFirst() throws Exception {
        //given
        User user = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("Forum"));
        Ad ad = adRepository.save(
                newAd(user, category, "Item", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        commentRepository.save(newComment(ad, user, "first"));
        Thread.sleep(20);
        commentRepository.save(newComment(ad, user, "second"));
        Thread.sleep(20);
        Comment third = commentRepository.save(newComment(ad, user, "third"));

        //when
        var list = commentRepository.findByAdIdOrderByCreatedAtDesc(ad.getId());

        //then
        assertThat(list).hasSize(3);
        assertThat(list.getFirst().getId()).isEqualTo(third.getId());
        assertThat(list.getFirst().getText()).isEqualTo("third");
    }

    @Test
    @DisplayName("findByIdAndAdId returns comment when ids match")
    void givenComment_whenFindByIdAndAdId_thenFound() {
        //given
        User user = userRepository.save(getJaneRoeTransient());
        Category category = categoryRepository.save(newRootCategory("Board"));
        Ad ad = adRepository.save(
                newAd(user, category, "Sale", "описание", BigDecimal.ONE, Condition.USED, Status.ACTIVE));
        Comment saved = commentRepository.save(newComment(ad, user, "hello"));

        //when
        var found = commentRepository.findByIdAndAdId(saved.getId(), ad.getId());

        //then
        assertThat(found).isPresent();
        assertThat(found.get().getText()).isEqualTo("hello");
    }

    @Test
    @DisplayName("findByIdAndAdId returns empty when ad id does not match")
    void givenComment_whenFindByIdAndAdIdWrongAd_thenEmpty() {
        //given
        User user = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("WrongAd"));
        Ad ad = adRepository.save(
                newAd(user, category, "Ad", "описание", BigDecimal.ONE, Condition.USED, Status.ACTIVE));
        Comment saved = commentRepository.save(newComment(ad, user, "c"));

        //when
        var found = commentRepository.findByIdAndAdId(saved.getId(), ad.getId() + 999L);

        //then
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("existsByIdAndAuthor_KeycloakSub is true for matching author")
    void givenComment_whenExistsByIdAndAuthorKeycloakSub_thenTrue() {
        //given
        User user = userRepository.save(getJaneRoeTransient());
        Category category = categoryRepository.save(newRootCategory("Market"));
        Ad ad = adRepository.save(
                newAd(user, category, "Thing", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        Comment c = commentRepository.save(newComment(ad, user, "text"));

        //when
        boolean exists = commentRepository.existsByIdAndAuthor_KeycloakSub(c.getId(), user.getKeycloakSub());

        //then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByIdAndAuthor_KeycloakSub is false when subject does not match")
    void givenComment_whenExistsByIdAndWrongKeycloakSub_thenFalse() {
        //given
        User user = userRepository.save(getJohnDoeTransient());
        Category category = categoryRepository.save(newRootCategory("Z"));
        Ad ad = adRepository.save(newAd(user, category, "Z", "описание", BigDecimal.ONE, Condition.NEW, Status.ACTIVE));
        Comment c = commentRepository.save(newComment(ad, user, "c"));

        //when
        boolean exists = commentRepository.existsByIdAndAuthor_KeycloakSub(c.getId(), "kc-other");

        //then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Delete removes comment from database")
    void givenSavedComment_whenDeleteById_thenCommentIsRemoved() {
        //given
        User user = userRepository.save(getJaneRoeTransient());
        Category category = categoryRepository.save(newRootCategory("DelBoard"));
        Ad ad = adRepository.save(
                newAd(user, category, "Item", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        Comment saved = commentRepository.save(newComment(ad, user, "to remove"));

        //when
        commentRepository.deleteById(saved.getId());

        //then
        assertThat(commentRepository.findById(saved.getId())).isEmpty();
    }
}
