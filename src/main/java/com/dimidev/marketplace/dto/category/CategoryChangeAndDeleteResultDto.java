package com.dimidev.marketplace.dto.category;

public record CategoryChangeAndDeleteResultDto(
        Long deletedSubcategoryId,
        Long targetSubcategoryId,
        int movedAdsCount){
}
