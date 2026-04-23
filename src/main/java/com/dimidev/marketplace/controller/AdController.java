package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.AdApi;
import com.dimidev.marketplace.dto.ad.AdCreateUpdateDto;
import com.dimidev.marketplace.dto.ad.AdConditionParamDto;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.dto.ad.AdStatusParamDto;
import com.dimidev.marketplace.dto.ad.AdStatusUpdateDto;
import com.dimidev.marketplace.service.ad.AdService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.data.web.PagedModel;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/v1/ads")
@RequiredArgsConstructor
@Validated
@Slf4j
public class AdController implements AdApi {

    private final AdService adService;

    @Override
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AdDto create(@RequestPart("ad") AdCreateUpdateDto dto,
                        @RequestPart(name = "images", required = false) List<MultipartFile> images) {
        log.info("Получен запрос на создание ad");
        return adService.create(dto, images);
    }

    @Override
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AdDto update(@PathVariable Long id,
                        @RequestPart("ad") AdCreateUpdateDto dto,
                        @RequestPart(name = "deleteImageIds", required = false)List<Long> deleteImageIds,
                        @RequestPart(name = "images", required = false) List<MultipartFile> images) {
        log.info("Получен запрос на обновление ad c id={}", id);
        return adService.update(id, dto, deleteImageIds, images);
    }

    @Override
    @GetMapping("/{id}")
    public AdDto getById(@PathVariable Long id) {
        log.info("Получен запрос на получение ad по id={}", id);
        return adService.getById(id);
    }

    @Override
    @GetMapping
    public PagedModel<AdDto> getAll(@RequestParam(required = false) List<Long> categoryIds,
                                    @RequestParam(required = false) BigDecimal priceFrom,
                                    @RequestParam(required = false) BigDecimal priceTo,
                                    @RequestParam(required = false) AdConditionParamDto condition,
                                    @RequestParam(required = false) String query,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        log.info("Получен запрос на получение списка ad");
        return adService.getAll(categoryIds, priceFrom, priceTo, condition, query, page, size);
    }

    @Override
    @GetMapping("/users/{id}")
    public PagedModel<AdDto> getAllByUserId(@PathVariable Long id,
                                            @RequestParam(required = false) List<Long> categoryIds,
                                            @RequestParam(required = false) BigDecimal priceFrom,
                                            @RequestParam(required = false) BigDecimal priceTo,
                                            @RequestParam(required = false) AdConditionParamDto condition,
                                            @RequestParam(required = false) List<AdStatusParamDto> statuses,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        log.info("Получен запрос на получение списка ad пользователя id={}", id);
        return adService.getAllByUserId(id, categoryIds, priceFrom, priceTo, condition, statuses, page, size);
    }


    @Override
    @DeleteMapping("/{id}")
    public void deleteById(@PathVariable Long id) {
        log.info("Получен запрос на удаление ad с id={}", id);
        adService.deleteById(id);
    }

    @Override
    @PatchMapping("/{id}/status")
    public AdDto patchStatus(@PathVariable Long id, @RequestBody AdStatusUpdateDto dto) {
        log.info("Получен запрос на обновление статуса ad c id={}", id);
        return adService.updateStatus(id, dto.status());
    }
}

