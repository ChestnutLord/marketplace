package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.recommendation.UserViewStatistics;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserViewStatisticsRepository extends JpaRepository<UserViewStatistics, Long> {
}
