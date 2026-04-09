package com.dimidev.marketplace.config;

import com.dimidev.marketplace.service.UserProvisioningService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * Конвертация JWT в {@link JwtAuthenticationToken}: вычисление прикладной роли из claim {@code roles}
 * и JIT-синхронизация локального пользователя.
 * <p>
 * {@link JwtAuthenticationToken#getName()} остаётся {@link Jwt#getSubject()} — это стабильный {@code sub} Keycloak.
 * Для Spring Security выставляется ровно одна authority: {@code ROLE_ADMIN}, если в claim есть {@code admin}/{@code ROLE_admin},
 * иначе {@code ROLE_USER}.
 */
@Component
@RequiredArgsConstructor
public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserProvisioningService userProvisioningService;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        userProvisioningService.provisionUser(jwt);
        return new JwtAuthenticationToken(jwt, authorities);
    }

    private static Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles != null) {
            for (String raw : roles) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                if ("ROLE_admin".equalsIgnoreCase(raw.trim())) {
                    return List.of(new SimpleGrantedAuthority("ROLE_ADMIN"));
                }
            }
        }
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }
}
