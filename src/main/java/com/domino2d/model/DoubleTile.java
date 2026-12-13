package com.domino2d.model;

import java.awt.Color;
import java.awt.Graphics2D;

public class DoubleTile extends DominoEntity {
    private static final long serialVersionUID = 1L;

    public DoubleTile(int value) {
        super(value, value);
    }

    @Override
    public int calculatePoints() {
        return getPipSum() + 4;
    }

    @Override
    public DominoEntity createFlippedCopy() {
        return new DoubleTile(getLeftValue());
    }

    @Override
    public void render(Graphics2D g2, int x, int y, int width, int height) {
        paintDominoBody(g2, x, y, width, height, new Color(255, 243, 205));
    }
}