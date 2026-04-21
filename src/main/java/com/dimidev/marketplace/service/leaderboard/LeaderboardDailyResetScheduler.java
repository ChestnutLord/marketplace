package com.dimidev.marketplace.service.leaderboard;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LeaderboardDailyResetScheduler {

    private final LeaderboardService leaderboardService;

    @Scheduled(cron = "${app.leaderboard.daily-reset-cron}", zone = "${app.leaderboard.daily-reset-zone}")
    public void resetDailyLeaderboard() {
        log.info("Clearing daily leaderboard key {}", LeaderboardService.USER_LEADERBOARD_KEY);
        leaderboardService.resetDailyLeaderboard();
    }
}


