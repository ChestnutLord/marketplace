package com.dimidev.marketplace.service;

import com.dimidev.marketplace.service.ad.*;
import com.dimidev.marketplace.service.comment.*;
import com.dimidev.marketplace.service.category.*;
import com.dimidev.marketplace.service.leaderboard.*;
import com.dimidev.marketplace.service.notification.*;
import com.dimidev.marketplace.service.outbox.*;
import com.dimidev.marketplace.service.storage.*;
import com.dimidev.marketplace.service.user.*;
import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.model.user.User;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUserService currentUserService;

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("getRequiredUser returns user when authenticated and user exists by sub")
    void givenAuthenticatedUserExistsBySub_whenGetRequiredUser_thenReturnsUser() {
        //given
        User user = DataUtils.getJohnDoeTransient();
        user.setId(1L);
        given(userRepository.findByKeycloakSub(user.getKeycloakSub())).willReturn(Optional.of(user));
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(user.getKeycloakSub(), null, "ROLE_USER"));

        //when
        User result = currentUserService.getRequiredUser();

        //then
        assertThat(result).isSameAs(user);
    }

    @Test
    @DisplayName("getRequiredUser throws UNAUTHORIZED when authentication is null")
    void givenNoAuthentication_whenGetRequiredUser_thenThrowsUnauthorized() {
        //given
        SecurityContextHolder.getContext().setAuthentication(null);

        //when
        //then
        assertThatThrownBy(() -> currentUserService.getRequiredUser())
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("getRequiredUser throws UNAUTHORIZED when token is not authenticated")
    void givenUnauthenticatedToken_whenGetRequiredUser_thenThrowsUnauthorized() {
        //given
        TestingAuthenticationToken token = new TestingAuthenticationToken("sub", "creds");
        token.setAuthenticated(false);
        SecurityContextHolder.getContext().setAuthentication(token);

        //when
        //then
        assertThatThrownBy(() -> currentUserService.getRequiredUser())
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("getRequiredUser throws INTERNAL_SERVER_ERROR when user row missing after JIT")
    void givenNoUserRowForSub_whenGetRequiredUser_thenThrowsInternalServerError() {
        //given
        given(userRepository.findByKeycloakSub("sub-x")).willReturn(Optional.empty());
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("sub-x", null, "ROLE_USER"));

        //when
        //then
        assertThatThrownBy(() -> currentUserService.getRequiredUser())
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
