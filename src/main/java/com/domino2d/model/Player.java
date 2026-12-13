package com.domino2d.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public abstract class Player implements PointCalculable, Serializable {
    private static final long serialVersionUID = 1L;
    private final String name;
    private final List<DominoEntity> hand = new ArrayList<>();
    private int score;

    protected Player(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public List<DominoEntity> getHand() {
        return Collections.unmodifiableList(hand);
    }

    public void addTile(DominoEntity tile) {
        if (tile != null) {
            hand.add(tile);
        }
    }

    public boolean removeTile(DominoEntity tile) {
        return hand.remove(tile);
    }

    public void clearHand() {
        hand.clear();
    }

    public int getScore() {
        return score;
    }

    public void addScore(int points) {
        this.score += Math.max(0, points);
    }

    public void sortHandDescending() {
        hand.sort(Comparator.comparingInt(DominoEntity::calculatePoints).reversed());
    }

    public List<DominoEntity> findMatchingTiles(Integer leftEnd, Integer rightEnd) {
        if (leftEnd == null || rightEnd == null) {
            return new ArrayList<>(hand);
        }
        return hand.stream()
                .filter(t -> t.matches(leftEnd) || t.matches(rightEnd))
                .collect(Collectors.toList());
    }

    @Override
    public int calculatePoints() {
        int total = 0;
        for (DominoEntity tile : hand) {
            total += tile.getPipSum();
        }
        return total;
    }

    public abstract DominoEntity chooseMove(List<DominoEntity> validTiles, int difficultyLevel);
}