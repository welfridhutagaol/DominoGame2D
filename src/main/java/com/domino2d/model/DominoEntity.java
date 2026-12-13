package com.domino2d.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.io.Serializable;
import java.util.Objects;

public abstract class DominoEntity implements PointCalculable, Serializable {
    private static final long serialVersionUID = 1L;
    private final int leftValue;
    private final int rightValue;

    protected DominoEntity(int leftValue, int rightValue) {
        this.leftValue = leftValue;
        this.rightValue = rightValue;
    }

    public int getLeftValue() {
        return leftValue;
    }

    public int getRightValue() {
        return rightValue;
    }

    public int getPipSum() {
        return leftValue + rightValue;
    }

    public boolean matches(int endValue) {
        return leftValue == endValue || rightValue == endValue;
    }

    public abstract DominoEntity createFlippedCopy();

    public abstract void render(Graphics2D g2, int x, int y, int width, int height);

    protected void paintDominoBody(Graphics2D g2, int x, int y, int width, int height, Color fillColor) {
        g2.setColor(fillColor);
        g2.fillRoundRect(x, y, width, height, 10, 10);
        g2.setColor(new Color(45, 45, 45));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(x, y, width, height, 10, 10);

        if (width >= height) {
            int midX = x + width / 2;
            g2.drawLine(midX, y + 6, midX, y + height - 6);
            paintPips(g2, leftValue, x, y, width / 2, height);
            paintPips(g2, rightValue, midX, y, width / 2, height);
        } else {
            int midY = y + height / 2;
            g2.drawLine(x + 6, midY, x + width - 6, midY);
            paintPips(g2, leftValue, x, y, width, height / 2);
            paintPips(g2, rightValue, x, midY, width, height / 2);
        }
    }

    private void paintPips(Graphics2D g2, int pips, int bx, int by, int bw, int bh) {
        int radius = Math.max(3, Math.min(bw, bh) / 10);
        int cx = bx + bw / 2;
        int cy = by + bh / 2;
        int dx = bw / 4;
        int dy = bh / 4;

        g2.setColor(new Color(25, 25, 25));
        if (pips == 1 || pips == 3 || pips == 5) {
            g2.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
        }
        if (pips >= 2) {
            g2.fillOval(cx - dx - radius, cy - dy - radius, radius * 2, radius * 2);
            g2.fillOval(cx + dx - radius, cy + dy - radius, radius * 2, radius * 2);
        }
        if (pips >= 4) {
            g2.fillOval(cx + dx - radius, cy - dy - radius, radius * 2, radius * 2);
            g2.fillOval(cx - dx - radius, cy + dy - radius, radius * 2, radius * 2);
        }
        if (pips == 6) {
            g2.fillOval(cx - dx - radius, cy - radius, radius * 2, radius * 2);
            g2.fillOval(cx + dx - radius, cy - radius, radius * 2, radius * 2);
        }
    }

    @Override
    public String toString() {
        return "[" + leftValue + "|" + rightValue + "]";
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof DominoEntity other)) {
            return false;
        }
        return (leftValue == other.leftValue && rightValue == other.rightValue)
                || (leftValue == other.rightValue && rightValue == other.leftValue);
    }

    @Override
    public int hashCode() {
        int a = Math.min(leftValue, rightValue);
        int b = Math.max(leftValue, rightValue);
        return Objects.hash(a, b);
    }
}