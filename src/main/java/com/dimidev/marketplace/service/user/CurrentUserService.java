package com.dimidev.marketplace.service.user;

import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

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
        User user = userRepository.findByKeycloakSub(sub).orElse(null);
        if (user == null) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Пользователь для sub=" + sub + " не найден после JIT provisioning");
        }
        return user;
    }

    public Optional<Long> getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Optional.empty();
        }
        return userRepository.findByKeycloakSub(authentication.getName()).map(User::getId);
    }
}


