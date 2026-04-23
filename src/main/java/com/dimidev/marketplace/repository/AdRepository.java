package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.ad.Ad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface AdRepository extends JpaRepository<Ad, Long>, JpaSpecificationExecutor<Ad> {

    @Query(value = """
            SELECT ads.*
            FROM ads AS ads
            WHERE ads.status = 'ACTIVE'
              AND (CAST(:categoryIds AS bigint[]) IS NULL OR ads.category_id = ANY(CAST(:categoryIds AS bigint[])))
              AND (CAST(:priceFrom AS numeric) IS NULL OR ads.price >= :priceFrom)
              AND (CAST(:priceTo AS numeric) IS NULL OR ads.price <= :priceTo)
              AND (:itemCondition IS NULL OR ads.condition = :itemCondition)
              AND (CAST(:query AS text) IS NULL OR ads.search_vector @@ plainto_tsquery('russian', :query))
            ORDER BY ads.created_at DESC
            """,
            countQuery = """
            SELECT COUNT(ads.id)
            FROM ads AS ads
            WHERE ads.status = 'ACTIVE'
              AND (CAST(:categoryIds AS bigint[]) IS NULL OR ads.category_id = ANY(CAST(:categoryIds AS bigint[])))
              AND (CAST(:priceFrom AS numeric) IS NULL OR ads.price >= :priceFrom)
              AND (CAST(:priceTo AS numeric) IS NULL OR ads.price <= :priceTo)
              AND (:itemCondition IS NULL OR ads.condition = :itemCondition)
              AND (CAST(:query AS text) IS NULL OR ads.search_vector @@ plainto_tsquery('russian', :query))
            """,
            nativeQuery = true)
    Page<Ad> searchWithFts(@Param("categoryIds") List<Long> categoryIds,
                           @Param("priceFrom") BigDecimal priceFrom,
                           @Param("priceTo") BigDecimal priceTo,
                           @Param("itemCondition") String itemCondition,
                           @Param("query") String query,
                           Pageable pageable);

    default List<Ad> searchWithFts(List<Long> categoryIds,
                                   BigDecimal priceFrom,
                                   BigDecimal priceTo,
                                   String itemCondition,
                                   String query) {
        return searchWithFts(categoryIds, priceFrom, priceTo, itemCondition, query, Pageable.unpaged()).getContent();
    }

    List<Ad> findAllByAuthorId(Long id);

    void deleteAllByAuthorId(Long id);

    boolean existsByIdAndAuthor_KeycloakSub(Long id, String keycloakSub);

    long countByCategoryIdIn(List<Long> categoryIds);

    List<Ad> findAllByCategoryId(Long categoryId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE ads SET category_id = :targetCategoryId WHERE category_id = :sourceCategoryId",
            nativeQuery = true)
    int reassignCategories(@Param("targetCategoryId") Long targetCategoryId,
                           @Param("sourceCategoryId") Long sourceCategoryId);

    @Query(value = """
            SELECT ads.*
            FROM ads
            WHERE ads.status = 'ACTIVE'
              AND ads.category_id IN (:categoryIds)
            ORDER BY ads.created_at DESC
            """, nativeQuery = true)
    List<Ad> findRecommendationCandidates(@Param("categoryIds") List<Long> categoryIds);
}
