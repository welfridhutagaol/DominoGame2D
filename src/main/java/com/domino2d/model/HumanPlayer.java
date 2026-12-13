package com.domino2d.model;

import java.util.List;

public class HumanPlayer extends Player {
    private static final long serialVersionUID = 1L;

    public HumanPlayer(String name) {
        super(name);
    }

    @Override
    public DominoEntity chooseMove(List<DominoEntity> validTiles, int difficultyLevel) {
        return validTiles.isEmpty() ? null : validTiles.get(0);
    }
}