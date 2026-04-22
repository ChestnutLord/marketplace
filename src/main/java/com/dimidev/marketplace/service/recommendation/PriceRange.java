package com.dimidev.marketplace.service.recommendation;

import java.math.BigDecimal;

public enum PriceRange {
    RANGE_0_1000("0-1000", BigDecimal.ZERO, new BigDecimal("1000")),
    RANGE_1000_5000("1000-5000", new BigDecimal("1000"), new BigDecimal("5000")),
    RANGE_5000_PLUS("5000+", new BigDecimal("5000"), null);

    private final String value;
    private final BigDecimal minInclusive;
    private final BigDecimal maxExclusive;

    PriceRange(String value, BigDecimal minInclusive, BigDecimal maxExclusive) {
        this.value = value;
        this.minInclusive = minInclusive;
        this.maxExclusive = maxExclusive;
    }

    public String value() {
        return value;
    }

    public static PriceRange definePriceRangeByPrice(BigDecimal price) {
        for (PriceRange range : values()) {
            if (price.compareTo(range.minInclusive) < 0) {
                continue;
            }
            if (range.maxExclusive != null && price.compareTo(range.maxExclusive) >= 0) {
                continue;
            }
            return range;
        }
        throw new IllegalStateException("Цена не попадает ни в один диапазон: " + price);
    }

    public static PriceRange definePriceRangeByValue(String value) {
        for (PriceRange range : values()) {
            if (range.value.equals(value)) {
                return range;
            }
        }
        throw new IllegalArgumentException("Неизвестный диапазон цены: " + value);
    }
}
