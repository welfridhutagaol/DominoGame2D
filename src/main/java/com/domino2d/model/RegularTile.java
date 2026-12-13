package com.domino2d.model;

import java.awt.Color;
import java.awt.Graphics2D;

public class RegularTile extends DominoEntity {
    private static final long serialVersionUID = 1L;

    public RegularTile(int leftValue, int rightValue) {
        super(leftValue, rightValue);
    }

    @Override
    public int calculatePoints() {
        return getPipSum();
    }

    @Override
    public DominoEntity createFlippedCopy() {
        return new RegularTile(getRightValue(), getLeftValue());
    }

    @Override
    public void render(Graphics2D g2, int x, int y, int width, int height) {
        paintDominoBody(g2, x, y, width, height, new Color(252, 250, 242));
    }
}