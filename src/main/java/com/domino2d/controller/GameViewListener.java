package com.domino2d.controller;

import java.util.Map;

public interface GameViewListener {
    void onGameStateUpdated();
    void onLeaderboardLoaded(Map<String, Integer> topScores);
    void onUserAlert(String title, String message, boolean isError);
}