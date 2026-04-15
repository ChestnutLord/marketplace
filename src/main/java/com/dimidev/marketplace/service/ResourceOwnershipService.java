package com.dimidev.marketplace.service;

import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.model.Ad;
import com.dimidev.marketplace.model.Comment;
import com.dimidev.marketplace.model.User;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.repository.CommentRepository;
import com.dimidev.marketplace.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Проверка владения ресурсами по {@link User#getKeycloakSub()}, совпадающему с {@link Authentication#getName()}
 * (для JWT resource server это claim {@code sub}).
 */
@Service
@RequiredArgsConstructor
public class ResourceOwnershipService {

    private static final String ADMIN_AUTHORITY = "ROLE_ADMIN";
    private final AdRepository adRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

    /**
     * Текущий субъект из {@link SecurityContextHolder} — тот же {@code sub}, что в JWT после JIT.
     */
    public String currentKeycloakSub() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Требуется аутентификация");
        }
        return authentication.getName();
    }

    public boolean isCurrentUserAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (ADMIN_AUTHORITY.equalsIgnoreCase(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    public boolean isCurrentUserAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return isCurrentUserAdmin(authentication);
    }

    public boolean isOwnerOfUser(User user, Authentication authentication) { // todo: зачем этот метод? почему такое не везде используется
        if (isCurrentUserAdmin(authentication)) {
            return true;
        }
        if (user == null || user.getKeycloakSub() == null) {
            return false;
        }
        return user.getKeycloakSub().equals(authentication.getName());
    }

    public boolean isOwnerOfUser(Long userId, String currentUserSub) {
        return userRepository.existsByIdAndKeycloakSub(userId, currentUserSub);
    }

    public boolean isOwnerOfAd(Ad ad, Authentication authentication) { // todo: зачем этот метод? почему такое не везде используется
        if (isCurrentUserAdmin(authentication)) {
            return true;
        }
        if (ad == null || ad.getAuthor() == null || ad.getAuthor().getKeycloakSub() == null) {
            return false;
        }
        return ad.getAuthor().getKeycloakSub().equals(authentication.getName());
    }

    public boolean isOwnerOfAd(Long adId, String currentUserSub) {
        return adRepository.existsByIdAndAuthor_KeycloakSub(adId, currentUserSub);
    }

    public boolean isOwnerOfComment(Comment comment, Authentication authentication) { // todo: зачем этот метод? почему такое не везде используется
        if (isCurrentUserAdmin(authentication)) {
            return true;
        }
        if (comment == null || comment.getAuthor() == null || comment.getAuthor().getKeycloakSub() == null) {
            return false;
        }
        return comment.getAuthor().getKeycloakSub().equals(authentication.getName());
    }

    public boolean isOwnerOfComment(Long commentId, String currentUserSub) {
        return commentRepository.existsByIdAndAuthor_KeycloakSub(commentId, currentUserSub);
    }

    public void requireOwnerOfAd(Ad ad) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!isOwnerOfAd(ad, auth)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Нет прав на это объявление");
        }
    }

    public void requireOwnerOfComment(Comment comment) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!isOwnerOfComment(comment, auth)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Нет прав на этот комментарий");
        }
    }

    public void requireOwnerOfUser(User user) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!isOwnerOfUser(user, auth)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Нет прав на этот профиль");
        }
    }
}
