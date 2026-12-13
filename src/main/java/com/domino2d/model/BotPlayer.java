package com.domino2d.model;

import java.util.Comparator;
import java.util.List;

public class BotPlayer extends Player {
    private static final long serialVersionUID = 1L;

    public BotPlayer(String name) {
        super(name);
    }

    @Override
    public DominoEntity chooseMove(List<DominoEntity> validTiles, int difficultyLevel) {
        if (validTiles == null || validTiles.isEmpty()) {
            return null;
        }
        if (difficultyLevel >= 2) {
            // Level 2: prioritaskan kartu bernilai poin tertinggi (termasuk kartu balak)
            return validTiles.stream()
                    .max(Comparator.comparingInt(DominoEntity::calculatePoints))
                    .orElse(validTiles.get(0));
        }
        // Level 1: pilih kartu valid pertama yang tersedia
        return validTiles.get(0);
    }
}