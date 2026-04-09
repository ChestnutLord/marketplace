package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.Ad;
import com.dimidev.marketplace.model.Condition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface AdRepository extends JpaRepository<Ad, Long>, JpaSpecificationExecutor<Ad> {

    @Query(value = """
            SELECT *
            FROM ads
            WHERE status = 'ACTIVE'
              AND (CAST(:categoryIds AS bigint[]) IS NULL OR category_id = ANY(CAST(:categoryIds AS bigint[])))
              AND (CAST(:priceFrom AS numeric) IS NULL OR price >= :priceFrom)
              AND (CAST(:priceTo AS numeric) IS NULL OR price <= :priceTo)
              AND (CAST(:condition AS text) IS NULL OR condition = CAST(:condition AS text))
              AND (CAST(:query AS text) IS NULL OR search_vector @@ plainto_tsquery('russian', :query))
            ORDER BY created_at DESC
            """,
            nativeQuery = true)
    List<Ad> searchWithFts(@Param("categoryIds") List<Long> categoryIds,
                           @Param("priceFrom") BigDecimal priceFrom,
                           @Param("priceTo") BigDecimal priceTo,
                           @Param("condition") Condition condition,
                           @Param("query") String query);

    List<Ad> findAllByAuthorId(Long id);

    void deleteAllByAuthorId(Long id);

    boolean existsByIdAndAuthor_KeycloakSub(Long id, String keycloakSub);
}
