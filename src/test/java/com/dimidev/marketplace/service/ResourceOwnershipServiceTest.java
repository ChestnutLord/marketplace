package com.dimidev.marketplace.service;

import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.model.Ad;
import com.dimidev.marketplace.model.Comment;
import com.dimidev.marketplace.model.Condition;
import com.dimidev.marketplace.model.Status;
import com.dimidev.marketplace.model.User;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.repository.CommentRepository;
import com.dimidev.marketplace.repository.UserRepository;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class ResourceOwnershipServiceTest {

    @Mock
    private AdRepository adRepository;
    @Mock
    private CommentRepository commentRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ResourceOwnershipService resourceOwnershipService;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("currentKeycloakSub returns authentication name when authenticated")
    void givenAuthenticatedContext_whenCurrentKeycloakSub_thenReturnsPrincipalName() {
        //given
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("my-sub", null, "ROLE_USER"));

        //when
        String sub = resourceOwnershipService.currentKeycloakSub();

        //then
        assertThat(sub).isEqualTo("my-sub");
    }

    @Test
    @DisplayName("currentKeycloakSub throws UNAUTHORIZED when authentication is null")
    void givenNullAuthentication_whenCurrentKeycloakSub_thenThrowsUnauthorized() {
        //given
        SecurityContextHolder.getContext().setAuthentication(null);

        //when
        //then
        assertThatThrownBy(() -> resourceOwnershipService.currentKeycloakSub())
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("isCurrentUserAdmin returns true for ROLE_ADMIN")
    void givenAdminRole_whenIsCurrentUserAdmin_thenTrue() {
        //given
        Authentication auth = new TestingAuthenticationToken("u", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        //when
        boolean admin = resourceOwnershipService.isCurrentUserAdmin(auth);

        //then
        assertThat(admin).isTrue();
    }

    @Test
    @DisplayName("isCurrentUserAdmin returns false for non-admin role")
    void givenUserRole_whenIsCurrentUserAdmin_thenFalse() {
        //given
        Authentication auth = new TestingAuthenticationToken("u", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        //when
        boolean admin = resourceOwnershipService.isCurrentUserAdmin(auth);

        //then
        assertThat(admin).isFalse();
    }

    @Test
    @DisplayName("isCurrentUserAdmin returns false for null or not authenticated")
    void givenNullOrUnauthenticatedAuth_whenIsCurrentUserAdmin_thenFalse() {
        //given
        TestingAuthenticationToken token = new TestingAuthenticationToken("u", "p");
        token.setAuthenticated(false);

        //when
        boolean nullAuth = resourceOwnershipService.isCurrentUserAdmin(null);
        boolean anon = resourceOwnershipService.isCurrentUserAdmin(token);

        //then
        assertThat(nullAuth).isFalse();
        assertThat(anon).isFalse();
    }

    @Test
    @DisplayName("isOwnerOfUser(User, Authentication) respects admin, sub match, null user")
    void givenUserAndVariousAuthentications_whenIsOwnerOfUser_thenMatchesAdminOrSubRules() {
        //given
        User user = DataUtils.newUser("owner@example.com", "owner-sub");
        Authentication admin = new TestingAuthenticationToken("other", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        Authentication same = new TestingAuthenticationToken("owner-sub", null, "ROLE_USER");
        Authentication other = new TestingAuthenticationToken("x", null, "ROLE_USER");

        //when
        //then
        assertThat(resourceOwnershipService.isOwnerOfUser(user, admin)).isTrue();
        assertThat(resourceOwnershipService.isOwnerOfUser(user, same)).isTrue();
        assertThat(resourceOwnershipService.isOwnerOfUser(user, other)).isFalse();
        assertThat(resourceOwnershipService.isOwnerOfUser(null, same)).isFalse();
        user.setKeycloakSub(null);
        assertThat(resourceOwnershipService.isOwnerOfUser(user, same)).isFalse();
    }

    @Test
    @DisplayName("isOwnerOfUser(userId, sub) delegates to userRepository")
    void givenRepositoryFlags_whenIsOwnerOfUserById_thenReflectsExists() {
        //given
        given(userRepository.existsByIdAndKeycloakSub(5L, "s")).willReturn(true);

        //when
        boolean first = resourceOwnershipService.isOwnerOfUser(5L, "s");
        given(userRepository.existsByIdAndKeycloakSub(5L, "s")).willReturn(false);
        boolean second = resourceOwnershipService.isOwnerOfUser(5L, "s");

        //then
        assertThat(first).isTrue();
        assertThat(second).isFalse();
    }

    @Test
    @DisplayName("isOwnerOfAd(Ad, Authentication) respects admin, author sub, null ad")
    void givenAdAndVariousAuthentications_whenIsOwnerOfAd_thenMatchesAdminOrAuthorRules() {
        //given
        User author = DataUtils.newUser("author@example.com", "author");
        Ad ad = DataUtils.newAd(author, null, "t", "d", java.math.BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        Authentication admin = new TestingAuthenticationToken("x", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        Authentication authorAuth = new TestingAuthenticationToken("author", null, "ROLE_USER");

        //when
        //then
        assertThat(resourceOwnershipService.isOwnerOfAd(ad, admin)).isTrue();
        assertThat(resourceOwnershipService.isOwnerOfAd(ad, authorAuth)).isTrue();
        assertThat(resourceOwnershipService.isOwnerOfAd(ad,
                new TestingAuthenticationToken("other", null, "ROLE_USER"))).isFalse();
        assertThat(resourceOwnershipService.isOwnerOfAd(null, authorAuth)).isFalse();
        ad.setAuthor(null);
        assertThat(resourceOwnershipService.isOwnerOfAd(ad, authorAuth)).isFalse();
    }

    @Test
    @DisplayName("isOwnerOfAd(adId, sub) delegates to adRepository")
    void givenAdIdAndSub_whenIsOwnerOfAdById_thenDelegatesToRepository() {
        //given
        given(adRepository.existsByIdAndAuthor_KeycloakSub(3L, "s")).willReturn(true);

        //when
        boolean owner = resourceOwnershipService.isOwnerOfAd(3L, "s");

        //then
        assertThat(owner).isTrue();
    }

    @Test
    @DisplayName("isOwnerOfComment(Comment, Authentication) respects admin and author sub")
    void givenCommentAndVariousAuthentications_whenIsOwnerOfComment_thenMatchesRules() {
        //given
        User author = DataUtils.newUser("c-author@example.com", "c-author");
        Comment comment = DataUtils.newComment(
                DataUtils.newAd(null, null, "t", "d", java.math.BigDecimal.ONE, Condition.NEW, Status.ACTIVE),
                author, "txt");
        Authentication admin = new TestingAuthenticationToken("x", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        Authentication ok = new TestingAuthenticationToken("c-author", null, "ROLE_USER");

        //when
        //then
        assertThat(resourceOwnershipService.isOwnerOfComment(comment, admin)).isTrue();
        assertThat(resourceOwnershipService.isOwnerOfComment(comment, ok)).isTrue();
        assertThat(resourceOwnershipService.isOwnerOfComment(comment,
                new TestingAuthenticationToken("no", null, "ROLE_USER"))).isFalse();
    }

    @Test
    @DisplayName("isOwnerOfComment(commentId, sub) delegates to commentRepository")
    void givenCommentIdAndSub_whenIsOwnerOfCommentById_thenDelegatesToRepository() {
        //given
        given(commentRepository.existsByIdAndAuthor_KeycloakSub(9L, "s")).willReturn(true);

        //when
        boolean owner = resourceOwnershipService.isOwnerOfComment(9L, "s");

        //then
        assertThat(owner).isTrue();
    }

    @Test
    @DisplayName("requireOwnerOfAd throws FORBIDDEN when current sub is not ad author")
    void givenAdAndNonOwnerAuth_whenRequireOwnerOfAd_thenThrowsForbidden() {
        //given
        User author = DataUtils.newUser("a@example.com", "a");
        Ad ad = DataUtils.newAd(author, null, "t", "d", java.math.BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("b", null, "ROLE_USER"));

        //when
        //then
        assertThatThrownBy(() -> resourceOwnershipService.requireOwnerOfAd(ad))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("requireOwnerOfAd does not throw when current sub matches author")
    void givenAdAndOwnerAuth_whenRequireOwnerOfAd_thenDoesNotThrow() {
        //given
        User author = DataUtils.newUser("a@example.com", "a");
        Ad ad = DataUtils.newAd(author, null, "t", "d", java.math.BigDecimal.ONE, Condition.NEW, Status.ACTIVE);
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("a", null, "ROLE_USER"));

        //when
        resourceOwnershipService.requireOwnerOfAd(ad);

        //then
    }

    @Test
    @DisplayName("requireOwnerOfComment throws FORBIDDEN when current user is not comment author")
    void givenCommentAndNonOwnerAuth_whenRequireOwnerOfComment_thenThrowsForbidden() {
        //given
        User author = DataUtils.newUser("c@example.com", "c");
        Comment comment = DataUtils.newComment(
                DataUtils.newAd(null, null, "t", "d", java.math.BigDecimal.ONE, Condition.NEW, Status.ACTIVE),
                author, "txt");
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("other", null, "ROLE_USER"));

        //when
        //then
        assertThatThrownBy(() -> resourceOwnershipService.requireOwnerOfComment(comment))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("requireOwnerOfUser throws FORBIDDEN when not same user and not admin")
    void givenUserAndNonMatchingAuth_whenRequireOwnerOfUser_thenThrowsForbidden() {
        //given
        User user = DataUtils.newUser("u@example.com", "u");
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("x", null, "ROLE_USER"));

        //when
        //then
        assertThatThrownBy(() -> resourceOwnershipService.requireOwnerOfUser(user))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("requireOwnerOfUser succeeds for ROLE_ADMIN")
    void givenUserAndAdminAuth_whenRequireOwnerOfUser_thenDoesNotThrow() {
        //given
        User user = DataUtils.newUser("u@example.com", "u");
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("admin", null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        //when
        resourceOwnershipService.requireOwnerOfUser(user);

        //then
    }
}
