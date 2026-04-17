package com.dimidev.marketplace.event;

public record AdCategoryChangedEvent(
        Long adId,
        Long ownerId,
        Long oldCategoryId,
        Long newCategoryId){
}
