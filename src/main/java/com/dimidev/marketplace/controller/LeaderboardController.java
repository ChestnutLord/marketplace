package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.LeaderboardApi;
import com.dimidev.marketplace.dto.leaderboard.LeaderboardEntryDto;
import com.dimidev.marketplace.service.leaderboard.LeaderboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/leaderboard")
@RequiredArgsConstructor
@Validated
@Slf4j
public class LeaderboardController implements LeaderboardApi {

    private final LeaderboardService leaderboardService;

    @Override
    @GetMapping("/users")
    public List<LeaderboardEntryDto> getTopUsers() {
        log.info("Получен запрос на получение топа пользователей leaderboard");
        return leaderboardService.getTopUsers();
    }

    @Override
    @GetMapping("/users/{userId}")
    public LeaderboardEntryDto getUserRank(@PathVariable Long userId) {
        log.info("Получен запрос на получение ранга пользователя userId={}", userId);
        return leaderboardService.getUserRank(userId);
    }
}

