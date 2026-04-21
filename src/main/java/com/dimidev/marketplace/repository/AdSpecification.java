package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.ad.Ad;
import com.dimidev.marketplace.model.ad.Condition;
import com.dimidev.marketplace.model.ad.Status;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;

public final class AdSpecification {

    private AdSpecification() {
    }

    public static Specification<Ad> hasCategoryIds(List<Long> categoryIds) {
        return (root, query, cb) -> {
            if (categoryIds == null || categoryIds.isEmpty()) {
                return null;
            }
            return root.get("category").get("id").in(categoryIds);
        };
    }

    public static Specification<Ad> priceGreaterThanOrEqual(BigDecimal priceFrom) {
        return (root, query, cb) -> {
            if (priceFrom == null) {
                return null;
            }
            return cb.greaterThanOrEqualTo(root.get("price"), priceFrom);
        };
    }

    public static Specification<Ad> priceLessThanOrEqual(BigDecimal priceTo) {
        return (root, query, cb) -> {
            if (priceTo == null) {
                return null;
            }
            return cb.lessThanOrEqualTo(root.get("price"), priceTo);
        };
    }

    public static Specification<Ad> hasCondition(Condition condition) {
        return (root, query, cb) -> {
            if (condition == null) {
                return null;
            }
            return cb.equal(root.get("condition"), condition);
        };
    }

    public static Specification<Ad> hasUserId(Long authorId) {
        return (root, query, cb) -> {
            if (authorId == null) {
                return null;
            }
            return cb.equal(root.get("author").get("id"), authorId);
        };
    }

    public static Specification<Ad> hasStatuses(List<Status> statuses) {
        return (root, query, cb) -> {
            if (statuses == null || statuses.isEmpty()) {
                return null;
            }
            return root.get("status").in(statuses);
        };
    }
}