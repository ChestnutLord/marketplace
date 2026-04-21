package com.dimidev.marketplace.service.leaderboard;

public enum LeaderboardActionType {
    USER_REGISTERED(50),
    AD_CREATED(20),
    COMMENT_CREATED(10);

    private final int points;

    LeaderboardActionType(int points) {
        this.points = points;
    }

    public int points() {
        return points;
    }
}


