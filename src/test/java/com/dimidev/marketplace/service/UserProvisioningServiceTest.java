package com.dimidev.marketplace.service;

import com.dimidev.marketplace.service.ad.*;
import com.dimidev.marketplace.service.comment.*;
import com.dimidev.marketplace.service.category.*;
import com.dimidev.marketplace.service.leaderboard.*;
import com.dimidev.marketplace.service.notification.*;
import com.dimidev.marketplace.service.outbox.*;
import com.dimidev.marketplace.service.storage.*;
import com.dimidev.marketplace.service.user.*;
import com.dimidev.marketplace.config.TransactionCallbacks;
import com.dimidev.marketplace.exception.DuplicateResourceException;
import com.dimidev.marketplace.model.user.Role;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.UserRepository;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UserProvisioningServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private KnownKeycloakSubRegistry knownKeycloakSubRegistry;

    @Mock
    private TransactionCallbacks transactionCallbacks;

    @Mock
    private OutboxService outboxService;

    @InjectMocks
    private UserProvisioningService userProvisioningService;

    @BeforeEach
    void stubAfterCommitRunsImmediately() {
        lenient().doAnswer(inv -> {
            inv.getArgument(0, Runnable.class).run();
            return null;
        }).when(transactionCallbacks).afterCommit(any(Runnable.class));
    }

    private static Jwt jwtWithSub(String sub) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("sub", sub)
                .claim("email", "user@example.com")
                .claim("given_name", "John")
                .claim("family_name", "Doe")
                .build();
    }

    @Test
    @DisplayName("provisionUser does not save when sub is already in Redis set")
    void givenSubKnownInRegistry_whenProvisionUser_thenSkipsCreate() {
        //given
        Jwt jwt = jwtWithSub("same-sub");
        given(knownKeycloakSubRegistry.isKnown("same-sub")).willReturn(true);

        //when
        userProvisioningService.provisionUser(jwt);

        //then
        verify(userRepository, never()).save(any(User.class));
        verify(userRepository, never()).findByKeycloakSub(any());
    }

    @Test
    @DisplayName("provisionUser does not save when user exists in DB but set was cold — repairs set")
    void givenUserExistsInDbButNotInRegistry_whenProvisionUser_thenRemembersSubAndSkipsCreate() {
        //given
        User existing = DataUtils.newUser("existing@example.com", "same-sub");
        existing.setId(1L);
        Jwt jwt = jwtWithSub("same-sub");
        given(knownKeycloakSubRegistry.isKnown("same-sub")).willReturn(false);
        given(userRepository.findByKeycloakSub("same-sub")).willReturn(Optional.of(existing));

        //when
        userProvisioningService.provisionUser(jwt);

        //then
        verify(knownKeycloakSubRegistry).remember("same-sub");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("provisionUser creates new user when sub is unknown")
    void givenUnknownSub_whenProvisionUser_thenCreatesUser() {
        //given
        Jwt jwt = jwtWithSub("new-sub");
        given(knownKeycloakSubRegistry.isKnown("new-sub")).willReturn(false);
        given(userRepository.findByKeycloakSub("new-sub")).willReturn(Optional.empty());
        given(userRepository.existsByEmail("user@example.com")).willReturn(false);
        User saved = DataUtils.newUser("user@example.com", "new-sub");
        saved.setId(10L);
        given(userRepository.save(any(User.class))).willReturn(saved);

        //when
        userProvisioningService.provisionUser(jwt);

        //then
        verify(userRepository).save(any(User.class));
        verify(knownKeycloakSubRegistry).remember("new-sub");
    }

    @Test
    @DisplayName("provisionUser assigns ADMIN when roles claim contains admin")
    void givenJwtWithAdminInRolesClaim_whenProvisionUser_thenAssignsAdminRole() {
        //given
        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("sub", "admin-sub")
                .claim("email", "admin@example.com")
                .claim("roles", List.of("ROLE_admin"))
                .build();
        given(knownKeycloakSubRegistry.isKnown("admin-sub")).willReturn(false);
        given(userRepository.findByKeycloakSub("admin-sub")).willReturn(Optional.empty());
        given(userRepository.existsByEmail(any())).willReturn(false);
        User saved = DataUtils.newUser("admin@example.com", "admin-sub");
        saved.setId(11L);
        given(userRepository.save(any(User.class))).willAnswer(inv -> {
            User u = inv.getArgument(0);
            saved.setRole(u.getRole());
            return saved;
        });

        //when
        userProvisioningService.provisionUser(jwt);

        //then
        ArgumentCaptor<User> savedCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedCaptor.capture());
        assertThat(savedCaptor.getValue().getRole()).isEqualTo(Role.ADMIN);
        verify(knownKeycloakSubRegistry).remember("admin-sub");
        verify(outboxService, never()).saveEvent(any(), any(), eq("USER_POINTS_AWARDED"), any());
    }

    @Test
    @DisplayName("provisionUser throws DuplicateResourceException when email already exists")
    void givenEmailAlreadyTaken_whenProvisionUser_thenThrowsDuplicateResource() {
        //given
        Jwt jwt = jwtWithSub("s");
        given(knownKeycloakSubRegistry.isKnown("s")).willReturn(false);
        given(userRepository.findByKeycloakSub("s")).willReturn(Optional.empty());
        given(userRepository.existsByEmail("user@example.com")).willReturn(true);

        //when
        //then
        assertThatThrownBy(() -> userProvisioningService.provisionUser(jwt))
                .isInstanceOf(DuplicateResourceException.class);
        verify(knownKeycloakSubRegistry, never()).remember(any());
    }

    @Test
    @DisplayName("provisionUser throws DuplicateResourceException when phone already exists")
    void givenPhoneAlreadyTaken_whenProvisionUser_thenThrowsDuplicateResource() {
        //given
        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("sub", "s")
                .claim("email", "unique@example.com")
                .claim("phone", "+79991234567")
                .build();
        given(knownKeycloakSubRegistry.isKnown("s")).willReturn(false);
        given(userRepository.findByKeycloakSub("s")).willReturn(Optional.empty());
        given(userRepository.existsByEmail("unique@example.com")).willReturn(false);
        given(userRepository.existsByPhone("+79991234567")).willReturn(true);

        //when
        //then
        assertThatThrownBy(() -> userProvisioningService.provisionUser(jwt))
                .isInstanceOf(DuplicateResourceException.class);
        verify(knownKeycloakSubRegistry, never()).remember(any());
    }

    @Test
    @DisplayName("provisionUser throws IllegalStateException when JWT has no subject")
    void givenJwtWithoutSubject_whenProvisionUser_thenThrowsIllegalState() {
        //given
        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .build();

        //when
        //then
        assertThatThrownBy(() -> userProvisioningService.provisionUser(jwt))
                .isInstanceOf(IllegalStateException.class);
    }
}
