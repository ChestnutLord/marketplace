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

import static com.dimidev.marketplace.util.DataUtils.newAd;
import static com.dimidev.marketplace.util.DataUtils.newComment;
import static com.dimidev.marketplace.util.DataUtils.newRootCategory;
import static com.dimidev.marketplace.util.DataUtils.newUser;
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
        User author = userRepository.save(newUser("commenter@example.com", "kc-commenter"));
        Category cat = categoryRepository.save(newRootCategory("Forum"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Item", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        commentRepository.save(newComment(ad, author, "first"));
        Thread.sleep(20);
        commentRepository.save(newComment(ad, author, "second"));
        Thread.sleep(20);
        Comment third = commentRepository.save(newComment(ad, author, "third"));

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
        User author = userRepository.save(newUser("find@example.com", "kc-find-c"));
        Category cat = categoryRepository.save(newRootCategory("Board"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Sale", "описание", BigDecimal.ONE, Condition.USED, Status.ACTIVE));
        Comment saved = commentRepository.save(newComment(ad, author, "hello"));

        //when
        var found = commentRepository.findByIdAndAdId(saved.getId(), ad.getId());

        //then
        assertThat(found).isPresent();
        assertThat(found.get().getText()).isEqualTo("hello");
    }

    @Test
    @DisplayName("existsByIdAndAuthor_KeycloakSub is true for matching author")
    void givenComment_whenExistsByIdAndAuthorKeycloakSub_thenTrue() {
        //given
        User author = userRepository.save(newUser("auth@example.com", "kc-auth-comment"));
        Category cat = categoryRepository.save(newRootCategory("Market"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Thing", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        Comment c = commentRepository.save(newComment(ad, author, "text"));

        //when
        boolean exists = commentRepository.existsByIdAndAuthor_KeycloakSub(c.getId(), "kc-auth-comment");

        //then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByIdAndAuthor_KeycloakSub is false when subject does not match")
    void givenComment_whenExistsByIdAndWrongKeycloakSub_thenFalse() {
        //given
        User author = userRepository.save(newUser("u1@example.com", "kc-u1"));
        Category cat = categoryRepository.save(newRootCategory("Z"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Z", "описание", BigDecimal.ONE, Condition.NEW, Status.ACTIVE));
        Comment c = commentRepository.save(newComment(ad, author, "c"));

        //when
        boolean exists = commentRepository.existsByIdAndAuthor_KeycloakSub(c.getId(), "kc-other");

        //then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("existsByIdAndAdId is true when comment belongs to ad")
    void givenComment_whenExistsByIdAndAdId_thenTrue() {
        //given
        User author = userRepository.save(newUser("adcheck@example.com", "kc-adcheck"));
        Category cat = categoryRepository.save(newRootCategory("Y"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Y", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        Comment c = commentRepository.save(newComment(ad, author, "reply"));

        //when
        boolean exists = commentRepository.existsByIdAndAdId(c.getId(), ad.getId());

        //then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("existsByIdAndAdId is false when ad id does not match")
    void givenComment_whenExistsByIdAndWrongAdId_thenFalse() {
        //given
        User author = userRepository.save(newUser("mix@example.com", "kc-mix"));
        Category cat = categoryRepository.save(newRootCategory("Mix"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Mix ad", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        Comment c = commentRepository.save(newComment(ad, author, "x"));

        //when
        boolean exists = commentRepository.existsByIdAndAdId(c.getId(), ad.getId() + 999L);

        //then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Delete removes comment from database")
    void givenSavedComment_whenDeleteById_thenCommentIsRemoved() {
        //given
        User author = userRepository.save(newUser("del-c@example.com", "kc-del-comment"));
        Category cat = categoryRepository.save(newRootCategory("DelBoard"));
        Ad ad = adRepository.save(
                newAd(author, cat, "Item", "описание", BigDecimal.TEN, Condition.NEW, Status.ACTIVE));
        Comment saved = commentRepository.save(newComment(ad, author, "to remove"));

        //when
        commentRepository.deleteById(saved.getId());

        //then
        assertThat(commentRepository.findById(saved.getId())).isEmpty();
    }
}
