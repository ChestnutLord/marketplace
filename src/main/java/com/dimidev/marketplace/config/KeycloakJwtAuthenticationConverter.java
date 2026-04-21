package com.dimidev.marketplace.config;

import com.dimidev.marketplace.service.user.UserProvisioningService;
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

