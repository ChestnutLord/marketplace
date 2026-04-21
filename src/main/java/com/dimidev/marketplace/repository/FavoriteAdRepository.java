package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.ad.FavoriteAd;
import com.dimidev.marketplace.model.ad.FavoriteAdId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FavoriteAdRepository extends JpaRepository<FavoriteAd, FavoriteAdId> {

    List<FavoriteAd> findAllByIdUserIdOrderByAddedAtDesc(Long userId);

    @Query("select f.id.userId from FavoriteAd f where f.id.adId = :adId")
    List<Long> findUserIdsByAdId(Long adId);
}
