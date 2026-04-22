package com.dimidev.marketplace.controller.api;

import com.dimidev.marketplace.dto.leaderboard.LeaderboardEntryDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;

import java.util.List;

@Tag(name = "Leaderboard", description = "Рейтинг пользователей")
public interface LeaderboardApi {

    @Operation(summary = "Получить топ 100 пользователей за последние 24 часа")
    List<LeaderboardEntryDto> getTopUsers();

    @Operation(summary = "Получить очки пользователя за последние 24 часа")
    LeaderboardEntryDto getUserRank(@Min(value = 1, message = "userId должен быть больше или равен 1") Long userId);
}
