package com.dimidev.marketplace.service.outbox;

public enum OutboxEventType {
    USER_POINTS_AWARDED("USER", "USER_POINTS_AWARDED"),
    AD_PRICE_CHANGED("AD", "AD_PRICE_CHANGED"),
    AD_CATEGORY_CHANGED("AD", "AD_CATEGORY_CHANGED"),
    USER_CREATED("USER", "USER_CREATED"),
    COMMENT_REPLY_CREATED("COMMENT", "COMMENT_REPLY_CREATED");

    private final String aggregateType;
    private final String eventType;

    OutboxEventType(String aggregateType, String eventType) {
        this.aggregateType = aggregateType;
        this.eventType = eventType;
    }

    public String aggregateType() {
        return aggregateType;
    }

    public String eventType() {
        return eventType;
    }
}

