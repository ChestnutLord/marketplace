package com.dimidev.marketplace.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true, securedEnabled = true)
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter) {
        http.csrf(CsrfConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        // Swagger/OpenAPI
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // UserController
                        .requestMatchers(HttpMethod.GET, "/v1/users/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/v1/users").hasRole("ADMIN")

                        // AdController
                        .requestMatchers(HttpMethod.GET, "/v1/ads", "/v1/ads/*", "/v1/ads/users/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/v1/ads").hasRole("USER")

                        // CommentController
                        .requestMatchers(HttpMethod.GET, "/v1/ads/*/comments").permitAll()
                        .requestMatchers(HttpMethod.POST, "/v1/ads/*/comments").hasRole("USER")

                        // CategoryController
                        .requestMatchers(HttpMethod.GET, "/v1/categories/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/v1/categories/parents", "/v1/categories/parents/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/v1/categories").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/v1/categories/subcategory-replacements").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/v1/categories/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/v1/categories/*/status").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/v1/categories/*").hasRole("ADMIN")

                        // LeaderboardController
                        .requestMatchers(HttpMethod.GET, "/v1/leaderboard/users", "/v1/leaderboard/users/*").permitAll()

                        // RecommendationController
                        .requestMatchers(HttpMethod.GET, "/v1/recommendations").hasRole("USER")

                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
        return http.build();
    }
}
