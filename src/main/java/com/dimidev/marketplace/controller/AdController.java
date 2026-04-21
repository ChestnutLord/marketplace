package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.AdApi;
import com.dimidev.marketplace.dto.ad.AdCreateUpdateDto;
import com.dimidev.marketplace.dto.ad.AdDto;
import com.dimidev.marketplace.dto.ad.AdStatusUpdateDto;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Status;
import com.dimidev.marketplace.service.ad.AdService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/ads")
@RequiredArgsConstructor
@Validated
public class AdController implements AdApi {

    private final AdService adService;

    @Override
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AdDto create(@RequestPart("ad") AdCreateUpdateDto dto,
                        @RequestPart(name = "images", required = false) List<MultipartFile> images) {
        return adService.create(dto, images);
    }

    @Override
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("@resourceOwnershipService.isOwnerOfAd(#id, authentication.name)")
    public AdDto update(@PathVariable Long id,
                        @RequestPart("ad") AdCreateUpdateDto dto,
                        @RequestPart(name = "deleteImageIds", required = false)List<Long> deleteImageIds,
                        @RequestPart(name = "images", required = false) List<MultipartFile> images) {
        return adService.update(id, dto, deleteImageIds, images);
    }

    @Override
    @GetMapping("/{id}")
    public AdDto getById(@PathVariable Long id) {
        return adService.getById(id);
    }

    @Override
    @GetMapping
    public List<AdDto> getAll(@RequestParam(required = false) List<Long> categoryIds,
                              @RequestParam(required = false) BigDecimal priceFrom,
                              @RequestParam(required = false) BigDecimal priceTo,
                              @RequestParam(required = false) Condition condition,
                              @RequestParam(required = false) String query) {
        return adService.getAll(categoryIds, priceFrom, priceTo, condition, query);
    }

    @Override
    @GetMapping("/users/{id}")
    public List<AdDto> getAllByUserId(@PathVariable Long id,
                                      @RequestParam(required = false) List<Long> categoryIds,
                                      @RequestParam(required = false) BigDecimal priceFrom,
                                      @RequestParam(required = false) BigDecimal priceTo,
                                      @RequestParam(required = false) Condition condition,
                                      @RequestParam(required = false) List<Status> statuses) {
        return adService.getAllByUserId(id, categoryIds, priceFrom, priceTo, condition, statuses);
    }


    @Override
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @resourceOwnershipService.isOwnerOfAd(#id, authentication.name)")
    public void deleteById(@PathVariable Long id) {
        adService.deleteById(id);
    }

    @Override
    @PatchMapping("/{id}/status")
    @PreAuthorize("@resourceOwnershipService.isOwnerOfAd(#id, authentication.name)")
    public AdDto patchStatus(@PathVariable Long id, @RequestBody AdStatusUpdateDto dto) {
        return adService.updateStatus(id, dto.status());
    }
}

