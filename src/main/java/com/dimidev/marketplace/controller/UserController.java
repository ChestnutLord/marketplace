package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.UserApi;
import com.dimidev.marketplace.dto.user.AvatarResponse;
import com.dimidev.marketplace.dto.user.UserCreateUpdateDto;
import com.dimidev.marketplace.dto.user.UserDto;
import com.dimidev.marketplace.service.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.web.PagedModel;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/v1/users")
@RequiredArgsConstructor
@Validated
@Slf4j
public class UserController implements UserApi {

    private final UserService userService;

    @Override
    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @RequestBody UserCreateUpdateDto dto) {
        log.info("Получен запрос на обновление пользователя id={}", id);
        return userService.update(id, dto);
    }

    @Override
    @GetMapping("/{id}")
    public UserDto getById(@PathVariable Long id) {
        log.info("Получен запрос на получение пользователя id={}", id);
        return userService.getById(id);
    }

    @Override
    @GetMapping
    public PagedModel<UserDto> getAll(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        log.info("Получен запрос на получение списка пользователей");
        return userService.getAll(page, size);
    }

    @Override
    @DeleteMapping("/{id}")
    public void deleteById(@PathVariable Long id) {
        log.info("Получен запрос на удаление пользователя id={}", id);
        userService.deleteById(id);
    }

    @Override
    @PostMapping(value = "/{id}/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AvatarResponse uploadAvatar(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        log.info("Получен запрос на загрузку аватара пользователя id={}", id);
        return userService.uploadAvatar(id, file);
    }
}

