package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.UserApi;
import com.dimidev.marketplace.dto.user.AvatarResponse;
import com.dimidev.marketplace.dto.user.UserCreateUpdateDto;
import com.dimidev.marketplace.dto.user.UserDto;
import com.dimidev.marketplace.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Validated
public class UserController implements UserApi {

    private final UserService userService;

    @Override
    @PutMapping("/{id}")
    @PreAuthorize("@resourceOwnershipService.isOwnerOfUser(#id, authentication.name)")
    public UserDto update(@PathVariable Long id, @RequestBody UserCreateUpdateDto dto) {
        return userService.update(id, dto);
    }

    @Override
    @GetMapping("/{id}")
    public UserDto getById(@PathVariable Long id) {
        return userService.getById(id);
    }

    @Override
    @GetMapping
    public List<UserDto> getAll() {
        return userService.getAll();
    }

    @Override
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @resourceOwnershipService.isOwnerOfUser(#id, authentication.name)")
    public void deleteById(@PathVariable Long id) {
        userService.deleteById(id);
    }

    @Override
    @PostMapping(value = "/{id}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@resourceOwnershipService.isOwnerOfUser(#id, authentication.name)")
    public AvatarResponse uploadAvatar(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        return userService.uploadAvatar(id, file);
    }
}

