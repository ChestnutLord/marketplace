package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.FavoriteAdApi;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.service.ad.FavoriteAdService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.web.PagedModel;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/users/{userId}/favorites")
@RequiredArgsConstructor
@Validated
@Slf4j
public class FavoriteAdController implements FavoriteAdApi {

    private final FavoriteAdService favoriteAdService;

    @Override
    @PostMapping("/{adId}")
    public void addById(@PathVariable Long userId,
                        @PathVariable Long adId) {
        log.info("Получен запрос на добавление adId={} в избранное userId={}", adId, userId);
        favoriteAdService.addById(userId, adId);
    }

    @Override
    @GetMapping
    public PagedModel<AdDto> getAll(@PathVariable Long userId,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        log.info("Получен запрос на получение избранных объявлений userId={}", userId);
        return favoriteAdService.getAll(userId, page, size);
    }

    @Override
    @DeleteMapping("/{adId}")
    public void deleteById(@PathVariable Long userId,
                           @PathVariable Long adId) {
        log.info("Получен запрос на удаление adId={} из избранного userId={}", adId, userId);
        favoriteAdService.deleteById(userId, adId);
    }
}

