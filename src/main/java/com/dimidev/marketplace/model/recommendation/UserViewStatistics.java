package com.dimidev.marketplace.model.recommendation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "user_view_statistics")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserViewStatistics {

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "category_stats", nullable = false, columnDefinition = "jsonb")
    private Map<String, Long> categoryStats = new HashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "price_stats", nullable = false, columnDefinition = "jsonb")
    private Map<String, Long> priceStats = new HashMap<>();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
