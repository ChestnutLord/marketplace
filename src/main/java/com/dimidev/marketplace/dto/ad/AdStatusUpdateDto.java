package com.dimidev.marketplace.dto.ad;

import com.dimidev.marketplace.model.ad.Status;
import jakarta.validation.constraints.NotNull;

public record AdStatusUpdateDto(
        @NotNull(message = "Статус объявления обязателен")
        Status status){
}
