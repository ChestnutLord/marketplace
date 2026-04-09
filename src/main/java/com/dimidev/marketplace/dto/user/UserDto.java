package com.dimidev.marketplace.dto.user;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;

public record UserDto(
        Long id,
        String firstName,
        String lastName,
        @JsonIgnore String avatarFileName,
        String avatarUrl,
        String email,
        String phone,
        String role,
        LocalDateTime createdAt
) {
}
