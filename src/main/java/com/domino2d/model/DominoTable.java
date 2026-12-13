package com.domino2d.model;

import com.domino2d.exception.InvalidDominoMoveException;
import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

public class DominoTable implements Serializable {
    private static final long serialVersionUID = 1L;
    private final Deque<DominoEntity> chain = new ArrayDeque<>();
    private Integer leftEnd;
    private Integer rightEnd;

    public boolean isEmpty() {
        return chain.isEmpty();
    }

    public Integer getLeftEnd() {
        return leftEnd;
    }

    public Integer getRightEnd() {
        return rightEnd;
    }

    public List<DominoEntity> getChain() {
        return new ArrayList<>(chain);
    }

    public void reset() {
        chain.clear();
        leftEnd = null;
        rightEnd = null;
    }

    public void placeLeft(DominoEntity tile) throws InvalidDominoMoveException {
        if (tile == null) {
            throw new InvalidDominoMoveException("Pilih kartu domino terlebih dahulu.");
        }
        if (isEmpty()) {
            chain.addFirst(tile);
            leftEnd = tile.getLeftValue();
            rightEnd = tile.getRightValue();
            return;
        }
        if (tile.getRightValue() == leftEnd) {
            chain.addFirst(tile);
            leftEnd = tile.getLeftValue();
        } else if (tile.getLeftValue() == leftEnd) {
            DominoEntity flipped = tile.createFlippedCopy();
            chain.addFirst(flipped);
            leftEnd = flipped.getLeftValue();
        } else {
            throw new InvalidDominoMoveException(
                    "Kartu " + tile + " tidak cocok dengan ujung kiri papan (" + leftEnd + ")."
            );
        }
    }

    public void placeRight(DominoEntity tile) throws InvalidDominoMoveException {
        if (tile == null) {
            throw new InvalidDominoMoveException("Pilih kartu domino terlebih dahulu.");
        }
        if (isEmpty()) {
            chain.addLast(tile);
            leftEnd = tile.getLeftValue();
            rightEnd = tile.getRightValue();
            return;
        }
        if (tile.getLeftValue() == rightEnd) {
            chain.addLast(tile);
            rightEnd = tile.getRightValue();
        } else if (tile.getRightValue() == rightEnd) {
            DominoEntity flipped = tile.createFlippedCopy();
            chain.addLast(flipped);
            rightEnd = flipped.getRightValue();
        } else {
            throw new InvalidDominoMoveException(
                    "Kartu " + tile + " tidak cocok dengan ujung kanan papan (" + rightEnd + ")."
            );
        }
    }

    public static List<DominoEntity> buildShuffledDeck() {
        List<DominoEntity> deck = new ArrayList<>();
        for (int i = 0; i <= 6; i++) {
            for (int j = i; j <= 6; j++) {
                if (i == j) {
                    deck.add(new DoubleTile(i));
                } else {
                    deck.add(new RegularTile(i, j));
                }
            }
        }
        Collections.shuffle(deck);
        return deck;
    }
}