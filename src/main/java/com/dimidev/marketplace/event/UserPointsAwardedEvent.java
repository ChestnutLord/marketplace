package com.dimidev.marketplace.event;

public record UserPointsAwardedEvent(
        Long userId,
        int points){
}
