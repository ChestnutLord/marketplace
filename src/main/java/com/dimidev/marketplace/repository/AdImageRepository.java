package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.ad.Image;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdImageRepository extends JpaRepository<Image, Long> {
}
