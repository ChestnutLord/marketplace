package com.dimidev.marketplace.service;

import com.dimidev.marketplace.exception.DuplicateResourceException;
import com.dimidev.marketplace.model.Role;
import com.dimidev.marketplace.model.User;
import com.dimidev.marketplace.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Just-In-Time синхронизация локального {@link User} с Keycloak по claim {@code sub}.
 * <p>
 * Вызывается при каждом запросе с валидным JWT (из {@link com.dimidev.marketplace.config.KeycloakJwtAuthenticationConverter}).
 * Для новой записи профиль (ФИО, email, phone) берётся из OIDC-claims; если пользователь уже существует,
 * его данные в локальной БД не изменяются.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserProvisioningService {

    private final UserRepository userRepository;

    /**
     * Находит пользователя по {@code jwt.getSubject()} или создаёт нового, подтягивая имя, email и phone из стандартных OIDC-claims.
     * Keycloak и social IdP могут отдавать разный набор полей: учитываются {@code given_name}/{@code family_name},
     * при их отсутствии — разбор {@code name}, email — {@code email} или синтетический адрес по {@code sub}.
     */
    @Transactional
    public User provisionUser(Jwt jwt) {
        String sub = requireSubject(jwt);
        return userRepository.findByKeycloakSub(sub) // todo Кэш?
                .orElseGet(() -> createNewUser(sub, jwt));
    }

    private User createNewUser(String sub, Jwt jwt) {
        ProfileSnapshot snap = ProfileSnapshot.fromJwt(jwt);
        assertNewUserUnique(sub, snap);
        User user = new User();
        user.setKeycloakSub(sub);
        user.setFirstName(snap.firstName());
        user.setLastName(snap.lastName());
        user.setEmail(snap.email());
        user.setPhone(snap.phone());
        user.setRole(resolveRoleFromJwt(jwt));
        try {
            User saved = userRepository.save(user);
            log.info("provisioning user created: userId={} sub={} role={}", saved.getId(), sub, saved.getRole());
            return saved;
        } catch (DataIntegrityViolationException ex) {
            // Гонка: два параллельных первых запроса с одним sub — повторно читаем по уникальному индексу.
            log.debug("provisioning concurrent create: sub={} message={}", sub, ex.getMessage());
            return userRepository.findByKeycloakSub(sub)
                    .orElseThrow(() -> ex);
        }
    }

    private void assertNewUserUnique(String sub, ProfileSnapshot snap) {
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
            throw new IllegalStateException("JWT без claim sub — JIT provisioning невозможен");
        }
        return sub;
    }

    /**
     * Тот же claim {@code roles}, что обрабатывает {@link com.dimidev.marketplace.config.KeycloakJwtAuthenticationConverter}.
     * Служебные роли Keycloak ({@code offline_access}, {@code default-roles-*} и т.д.) игнорируются; админ — по имени {@code admin} (без учёта регистра, с опциональным префиксом {@code ROLE_}).
     */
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

    /**
     * Снимок профиля из JWT: OIDC + типичные особенности social login (одно поле {@code name}).
     */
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
