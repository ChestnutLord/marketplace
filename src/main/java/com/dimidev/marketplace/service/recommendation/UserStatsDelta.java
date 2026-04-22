package com.dimidev.marketplace.service.recommendation;

import java.util.HashMap;
import java.util.Map;

public record UserStatsDelta(
        Map<String, Long> categoryDeltas,
        Map<String, Long> priceDeltas) {
    public static UserStatsDelta empty() {
        return new UserStatsDelta(new HashMap<>(), new HashMap<>());
    }
}
