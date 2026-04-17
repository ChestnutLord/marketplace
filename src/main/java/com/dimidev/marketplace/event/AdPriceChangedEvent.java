package com.dimidev.marketplace.event;

import java.math.BigDecimal;
import java.util.List;

public record AdPriceChangedEvent(
        Long adId,
        BigDecimal oldPrice,
        BigDecimal newPrice,
        List<Long> recipientUserIds){
}

