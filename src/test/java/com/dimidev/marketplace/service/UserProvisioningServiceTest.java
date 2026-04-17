package com.dimidev.marketplace.service;

import com.dimidev.marketplace.exception.DuplicateResourceException;
import com.dimidev.marketplace.model.Role;
import com.dimidev.marketplace.model.User;
import com.dimidev.marketplace.repository.UserRepository;
import com.dimidev.marketplace.util.DataUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class UserProvisioningServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OutboxService outboxService;

    @InjectMocks
    private UserProvisioningService userProvisioningService;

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
    @DisplayName("provisionUser returns existing user when found by Keycloak sub")
    void givenUserExistsByKeycloakSub_whenProvisionUser_thenReturnsExisting() {
        //given
        User existing = DataUtils.newUser("existing@example.com", "same-sub");
        existing.setId(1L);
        Jwt jwt = jwtWithSub("same-sub");
        given(userRepository.findByKeycloakSub("same-sub")).willReturn(Optional.of(existing));

        //when
        User result = userProvisioningService.provisionUser(jwt);

        //then
        assertThat(result).isSameAs(existing);
    }

    @Test
    @DisplayName("provisionUser creates new user when sub is unknown")
    void givenUnknownSub_whenProvisionUser_thenCreatesUser() {
        //given
        Jwt jwt = jwtWithSub("new-sub");
        given(userRepository.findByKeycloakSub("new-sub")).willReturn(Optional.empty());
        given(userRepository.existsByEmail("user@example.com")).willReturn(false);
        User saved = DataUtils.newUser("user@example.com", "new-sub");
        saved.setId(10L);
        given(userRepository.save(any(User.class))).willReturn(saved);

        //when
        User result = userProvisioningService.provisionUser(jwt);

        //then
        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getKeycloakSub()).isEqualTo("new-sub");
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
        User result = userProvisioningService.provisionUser(jwt);

        //then
        assertThat(result.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    @DisplayName("provisionUser throws DuplicateResourceException when email already exists")
    void givenEmailAlreadyTaken_whenProvisionUser_thenThrowsDuplicateResource() {
        //given
        Jwt jwt = jwtWithSub("s");
        given(userRepository.findByKeycloakSub("s")).willReturn(Optional.empty());
        given(userRepository.existsByEmail("user@example.com")).willReturn(true);

        //when
        //then
        assertThatThrownBy(() -> userProvisioningService.provisionUser(jwt))
                .isInstanceOf(DuplicateResourceException.class);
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
        given(userRepository.findByKeycloakSub("s")).willReturn(Optional.empty());
        given(userRepository.existsByEmail("unique@example.com")).willReturn(false);
        given(userRepository.existsByPhone("+79991234567")).willReturn(true);

        //when
        //then
        assertThatThrownBy(() -> userProvisioningService.provisionUser(jwt))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("provisionUser recovers user after DataIntegrityViolation on concurrent first save")
    void givenConcurrentInsertConflict_whenProvisionUser_thenRecoversByReloadingUser() {
        //given
        Jwt jwt = jwtWithSub("race-sub");
        given(userRepository.existsByEmail(any())).willReturn(false);
        User concurrent = DataUtils.newUser("race@example.com", "race-sub");
        concurrent.setId(20L);
        given(userRepository.save(any(User.class))).willThrow(new DataIntegrityViolationException("dup"));
        given(userRepository.findByKeycloakSub("race-sub")).willReturn(Optional.empty(), Optional.of(concurrent));

        //when
        User result = userProvisioningService.provisionUser(jwt);

        //then
        assertThat(result.getKeycloakSub()).isEqualTo("race-sub");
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
