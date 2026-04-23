package com.dimidev.marketplace.service.user;

import com.dimidev.marketplace.config.TransactionCallbacks;
import com.dimidev.marketplace.event.UserCreatedEvent;
import com.dimidev.marketplace.event.UserPointsAwardedEvent;
import com.dimidev.marketplace.exception.DuplicateResourceException;
import com.dimidev.marketplace.model.user.Role;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.UserRepository;
import com.dimidev.marketplace.service.leaderboard.LeaderboardActionType;
import com.dimidev.marketplace.service.outbox.OutboxEventType;
import com.dimidev.marketplace.service.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

// Just In Time: синхронизация локального юзера с Keycloak по claim sub; при создании - профиль из OIDC, уже есть - не трогаем.
@Service
@RequiredArgsConstructor
@Slf4j
public class UserProvisioningService {

    private final UserRepository userRepository;
    private final KnownKeycloakSubRegistry knownKeycloakSubRegistry;
    private final TransactionCallbacks transactionCallbacks;
    private final OutboxService outboxService;

    @Transactional
    public void provisionUser(Jwt jwt) {
        String sub = requireSubject(jwt);
        if (knownKeycloakSubRegistry.isKnown(sub)) {
            return;
        }
        if (userRepository.findByKeycloakSub(sub).isPresent()) {
            knownKeycloakSubRegistry.remember(sub);
            return;
        }
        createNewUser(sub, jwt);
    }

    private void createNewUser(String sub, Jwt jwt) {
        ProfileSnapshot snap = ProfileSnapshot.fromJwt(jwt);
        assertNewUserUnique(snap);
        User user = new User();
        user.setKeycloakSub(sub);
        user.setFirstName(snap.firstName());
        user.setLastName(snap.lastName());
        user.setEmail(snap.email());
        user.setPhone(snap.phone());
        user.setRole(resolveRoleFromJwt(jwt));
        User saved = userRepository.save(user);
        outboxService.saveEvent(
                OutboxEventType.USER_CREATED.aggregateType(),
                String.valueOf(saved.getId()),
                OutboxEventType.USER_CREATED.eventType(),
                new UserCreatedEvent(saved.getId(), saved.getEmail(), saved.getFirstName(), saved.getLastName())
        );
        if (saved.getRole() != Role.ADMIN) {
            outboxService.saveEvent(
                    OutboxEventType.USER_POINTS_AWARDED.aggregateType(),
                    String.valueOf(saved.getId()),
                    OutboxEventType.USER_POINTS_AWARDED.eventType(),
                    new UserPointsAwardedEvent(
                            saved.getId(),
                            LeaderboardActionType.USER_REGISTERED.points()
                    )
            );
        }
        transactionCallbacks.afterCommit(() -> knownKeycloakSubRegistry.remember(sub));
        log.info("provisioning user created: userId={} sub={} role={}", saved.getId(), sub, saved.getRole());
    }

    private void assertNewUserUnique(ProfileSnapshot snap) {
        if (userRepository.existsByEmail(snap.email())) {
            throw new DuplicateResourceException("Пользователь с таким email уже существует");
        }
        if (StringUtils.hasText(snap.phone()) && userRepository.existsByPhone(snap.phone())) {
            throw new DuplicateResourceException("Пользователь с таким номером телефона уже существует");
        }
    }

    private static String requireSubject(Jwt jwt) {
        String sub = jwt.getSubject();
        if (!StringUtils.hasText(sub)) {
            throw new IllegalStateException("JWT без claim sub - JIT provisioning невозможен");
        }
        return sub;
    }

    private static Role resolveRoleFromJwt(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null || roles.isEmpty()) {
            return Role.USER;
        }
        for (String raw : roles) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            String r = raw.trim();
            if (r.regionMatches(true, 0, "ROLE_", 0, 5)) {
                r = r.substring(5);
            }
            if ("admin".equalsIgnoreCase(r)) {
                return Role.ADMIN;
            }
        }
        return Role.USER;
    }

    private record ProfileSnapshot(String firstName, String lastName, String email, String phone) {

        static ProfileSnapshot fromJwt(Jwt jwt) {
            String given = trimToNull(jwt.getClaimAsString("given_name"));
            String family = trimToNull(jwt.getClaimAsString("family_name"));
            if (!StringUtils.hasText(given) && !StringUtils.hasText(family)) {
                String full = trimToNull(jwt.getClaimAsString("name"));
                if (StringUtils.hasText(full)) {
                    String[] parts = full.trim().split("\\s+", 2);
                    given = parts[0];
                    family = parts.length > 1 ? parts[1] : "-";
                }
            }
            if (!StringUtils.hasText(given)) {
                given = "User";
            }
            if (!StringUtils.hasText(family)) {
                family = "-";
            }
            return new ProfileSnapshot(
                    truncate(given, 100),
                    truncate(family, 100),
                    resolveEmail(jwt),
                    truncate(trimToNull(jwt.getClaimAsString("phone")), 32)
            );
        }

        private static String resolveEmail(Jwt jwt) {
            String email = trimToNull(jwt.getClaimAsString("email"));
            if (StringUtils.hasText(email)) {
                return truncate(email.trim().toLowerCase(), 255);
            }
            String preferred = trimToNull(jwt.getClaimAsString("preferred_username"));
            if (StringUtils.hasText(preferred)) {
                return truncate((preferred.trim().toLowerCase() + "@users.oidc.local"), 255);
            }
            String sub = jwt.getSubject();
            String safe = sub == null ? "unknown" : sub.replace('@', '_');
            return truncate("sub-" + safe + "@users.oidc.local", 255);
        }

        private static String trimToNull(String s) {
            if (s == null) {
                return null;
            }
            String t = s.trim();
            return t.isEmpty() ? null : t;
        }

        private static String truncate(String s, int max) {
            if (s == null || s.length() <= max) {
                return s;
            }
            return s.substring(0, max);
        }
    }
}


