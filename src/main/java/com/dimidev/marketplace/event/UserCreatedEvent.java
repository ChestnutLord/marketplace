package com.dimidev.marketplace.event;

public record UserCreatedEvent(
        Long userId,
        String email,
        String firstName,
        String lastName){
}
