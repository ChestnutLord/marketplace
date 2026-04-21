package com.dimidev.marketplace.controller;

import com.dimidev.marketplace.controller.api.LeaderboardApi;
import com.dimidev.marketplace.dto.leaderboard.LeaderboardEntryDto;
import com.dimidev.marketplace.service.leaderboard.LeaderboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
@RequiredArgsConstructor
@Validated
public class LeaderboardController implements LeaderboardApi {

    private final LeaderboardService leaderboardService;

    @Override
    @GetMapping("/users")
    public List<LeaderboardEntryDto> getTopUsers() {
        return leaderboardService.getTopUsers();
    }

    @Override
    @GetMapping("/users/{userId}")
    public LeaderboardEntryDto getUserRank(@PathVariable Long userId) {
        return leaderboardService.getUserRank(userId);
    }
}

