package com.dimidev.marketplace.service;

import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.model.User;
import com.dimidev.marketplace.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Доступ к локальному {@link User} текущего запроса по {@code sub} из {@link Authentication#getName()}.
 * <p>
 * JIT в {@link UserProvisioningService} выполняется при сборке {@link Authentication}; этот сервис
 * подгружает сущность из БД для FK (автор объявления, комментария и т.д.).
 */
@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public User getRequiredUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Требуется аутентификация");
        }
        String sub = authentication.getName();
        return userRepository.findByKeycloakSub(sub)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Пользователь для sub=" + sub + " не найден после JIT provisioning"));
    }
}
