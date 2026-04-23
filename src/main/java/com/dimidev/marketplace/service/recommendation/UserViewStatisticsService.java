package com.dimidev.marketplace.service.recommendation;

import com.dimidev.marketplace.model.recommendation.UserViewStatistics;
import com.dimidev.marketplace.repository.UserViewStatisticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.dimidev.marketplace.time.TimeZones;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserViewStatisticsService {

    private final UserViewStatisticsRepository userViewStatisticsRepository;

    @Transactional
    public void applyBatch(Map<Long, UserStatsDelta> deltas) {
        if (deltas == null || deltas.isEmpty()) {
            return;
        }
        LocalDateTime now = TimeZones.nowMoscowLocal();
        for (Map.Entry<Long, UserStatsDelta> entry : deltas.entrySet()) {
            Long userId = entry.getKey();
            UserStatsDelta delta = entry.getValue();
            UserViewStatistics stats = userViewStatisticsRepository.findById(userId)
                    .orElseGet(() -> {
                        UserViewStatistics created = new UserViewStatistics();
                        created.setUserId(userId);
                        created.setCategoryStats(new HashMap<>());
                        created.setPriceStats(new HashMap<>());
                        created.setUpdatedAt(now);
                        return created;
                    });

            merge(stats.getCategoryStats(), delta.categoryDeltas());
            merge(stats.getPriceStats(), delta.priceDeltas());
            stats.setUpdatedAt(now);
            userViewStatisticsRepository.save(stats);
        }
    }

    public Optional<UserViewStatistics> getByUserId(Long userId) {
        return userViewStatisticsRepository.findById(userId);
    }

    private void merge(Map<String, Long> target, Map<String, Long> delta) {
        if (delta == null || delta.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Long> entry : delta.entrySet()) {
            target.merge(entry.getKey(), entry.getValue(), Long::sum);
        }
    }
}
