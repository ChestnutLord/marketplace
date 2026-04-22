package com.dimidev.marketplace.event;

import java.math.BigDecimal;

public record AdViewEvent(
        Long userId,
        Long adId,
        Long categoryId,
        BigDecimal price,
        long timestamp){
}
