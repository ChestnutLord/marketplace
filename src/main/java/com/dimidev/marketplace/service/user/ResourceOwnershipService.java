package com.dimidev.marketplace.service.user;

import com.dimidev.marketplace.exception.ApiException;
import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.ad.Comment;
import com.dimidev.marketplace.model.user.User;
import com.dimidev.marketplace.repository.AdRepository;
import com.dimidev.marketplace.repository.CommentRepository;
import com.dimidev.marketplace.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ResourceOwnershipService {

    private static final String ADMIN_AUTHORITY = "ROLE_ADMIN";
    private final AdRepository adRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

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

    public boolean isOwnerOfUser(Long userId, String currentUserSub) {
        return userRepository.existsByIdAndKeycloakSub(userId, currentUserSub);
    }

    public boolean isOwnerOfAd(Long adId, String currentUserSub) {
        return adRepository.existsByIdAndAuthor_KeycloakSub(adId, currentUserSub);
    }

    public boolean isOwnerOfComment(Long commentId, String currentUserSub) {
        return commentRepository.existsByIdAndAuthor_KeycloakSub(commentId, currentUserSub);
    }

    public void requireOwnerOfAd(Ad ad) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!isAdminOrSameSub(auth, ad.getAuthor().getKeycloakSub())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Нет прав на это объявление");
        }
    }

    public void requireOwnerOfComment(Comment comment) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!isAdminOrSameSub(auth, comment.getAuthor().getKeycloakSub())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Нет прав на этот комментарий");
        }
    }

    public void requireOwnerOfUser(User user) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!isAdminOrSameSub(auth, user != null ? user.getKeycloakSub() : null)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Нет прав на этот профиль");
        }
    }

    private boolean isAdminOrSameSub(Authentication authentication, String ownerSub) {
        if (isCurrentUserAdmin(authentication)) {
            return true;
        }
        if (ownerSub == null || authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        return ownerSub.equals(authentication.getName());
    }
}


