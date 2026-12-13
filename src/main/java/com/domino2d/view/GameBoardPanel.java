package com.domino2d.view;

import com.domino2d.controller.GameController;
import com.domino2d.model.DominoEntity;
import com.domino2d.model.DominoTable;
import com.domino2d.model.GameEngine;
import com.domino2d.model.Player;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/**
 * Panel papan domino 2D untuk 4 pemain dengan rantai kartu ular yang rapi,
 * menempel rapat, berbelok ke bawah/atas, dan otomatis menyesuaikan ukuran.
 */
public class GameBoardPanel extends JPanel {
    private final GameController controller;
    private GameEngine overrideEngine;

    private final List<Rectangle> displayedHandBounds = new ArrayList<>();
    private final List<DominoEntity> displayedHandTiles = new ArrayList<>();
    private final List<DominoEntity> fallbackTableChain = new ArrayList<>();

    private DominoEntity draggedTile = null;
    private DominoEntity previewTile = null;
    private Point dragCurrentPoint = null;
    private Point dragOffset = new Point(0, 0);

    private Rectangle leftDropZone = new Rectangle();
    private Rectangle rightDropZone = new Rectangle();

    public GameBoardPanel() {
        this(null);
    }

    public GameBoardPanel(GameController controller) {
        this.controller = controller;
        setOpaque(true);
        installDragListeners();
    }

    public void setEngine(GameEngine engine) {
        this.overrideEngine = engine;
        repaint();
    }

    private GameEngine currentEngine() {
        if (overrideEngine != null) {
            return overrideEngine;
        }
        return controller != null ? controller.getEngine() : null;
    }

    private boolean isPausedSafe() {
        return controller != null && controller.isPaused();
    }

    private boolean canAcceptDrop(DominoEntity tile, String side) {
        GameEngine eng = currentEngine();
        if (eng == null || tile == null) {
            return false;
        }
        DominoTable table = eng.getTable();
        if (table == null) {
            return false;
        }
        if (table.isEmpty()) {
            return true;
        }
        int targetEnd = "LEFT".equalsIgnoreCase(side) ? table.getLeftEnd() : table.getRightEnd();
        return tile.getLeftValue() == targetEnd || tile.getRightValue() == targetEnd;
    }

    private void recordPlayedTile(DominoEntity tile, String side) {
        if (tile == null) {
            return;
        }
        if ("LEFT".equalsIgnoreCase(side)) {
            fallbackTableChain.add(0, tile);
        } else {
            fallbackTableChain.add(tile);
        }
    }

    @SuppressWarnings("unchecked")
    private List<DominoEntity> resolveBoardTiles(DominoTable table) {
        if (table != null) {
            String[] candidateMethods = {"getTiles", "getBoardTiles", "getChain", "getPlacedTiles", "getDominoes"};
            for (String methodName : candidateMethods) {
                try {
                    Method m = table.getClass().getMethod(methodName);
                    Object res = m.invoke(table);
                    if (res instanceof Collection<?>) {
                        List<DominoEntity> extracted = new ArrayList<>();
                        for (Object item : (Collection<?>) res) {
                            if (item instanceof DominoEntity) {
                                extracted.add((DominoEntity) item);
                            }
                        }
                        if (!extracted.isEmpty() || !table.isEmpty()) {
                            return extracted;
                        }
                    }
                } catch (ReflectiveOperationException ignored) {
                    // Coba kandidat method berikutnya
                }
            }
        }
        return fallbackTableChain;
    }

    private void installDragListeners() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                GameEngine eng = currentEngine();
                if (controller == null || eng == null || isPausedSafe()) {
                    return;
                }
                if (!eng.isHumanTurn() || eng.isRoundFinished()) {
                    return;
                }
                for (int i = displayedHandBounds.size() - 1; i >= 0; i--) {
                    Rectangle rect = displayedHandBounds.get(i);
                    if (rect.contains(e.getPoint()) && i < displayedHandTiles.size()) {
                        draggedTile = displayedHandTiles.get(i);
                        previewTile = draggedTile;
                        dragCurrentPoint = e.getPoint();
                        dragOffset = new Point(e.getX() - rect.x, e.getY() - rect.y);
                        repaint();
                        break;
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (draggedTile == null) {
                    return;
                }
                DominoEntity tileToPlay = draggedTile;
                Point releasePt = e.getPoint();
                draggedTile = null;
                dragCurrentPoint = null;

                GameEngine eng = currentEngine();
                if (controller != null && eng != null && !isPausedSafe()
                        && eng.isHumanTurn() && !eng.isRoundFinished()) {
                    String chosenSide = resolveDropSide(tileToPlay, releasePt);
                    if (chosenSide != null) {
                        previewTile = null;
                        recordPlayedTile(tileToPlay, chosenSide);
                        controller.playHumanTile(tileToPlay, chosenSide);
                    } else {
                        previewTile = tileToPlay;
                    }
                }
                repaint();
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (draggedTile != null) {
                    dragCurrentPoint = e.getPoint();
                    previewTile = draggedTile;
                    repaint();
                }
            }
        });
    }

    private String resolveDropSide(DominoEntity tile, Point pt) {
        DominoTable table = currentEngine().getTable();
        if (table != null && table.isEmpty()) {
            return "RIGHT";
        }

        boolean canLeft = canAcceptDrop(tile, "LEFT");
        boolean canRight = canAcceptDrop(tile, "RIGHT");
        if (!canLeft && !canRight) {
            return null;
        }

        boolean overLeft = leftDropZone.contains(pt);
        boolean overRight = rightDropZone.contains(pt);

        if (overLeft && canLeft && (!overRight || !canRight)) {
            return "LEFT";
        }
        if (overRight && canRight && (!overLeft || !canLeft)) {
            return "RIGHT";
        }
        if (canLeft && canRight) {
            return askSideChoice();
        }
        return canLeft ? "LEFT" : "RIGHT";
    }

    private String askSideChoice() {
        Object[] options = {"Kiri", "Kanan"};
        int choice = JOptionPane.showOptionDialog(
                this,
                "Kartu cocok di kedua ujung papan. Pasang di sisi mana?",
                "Pilih Sisi Papan",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );
        if (choice == 0) {
            return "LEFT";
        }
        if (choice == 1) {
            return "RIGHT";
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        GradientPaint feltBg = new GradientPaint(0, 0, new Color(18, 86, 46), 0, h, new Color(8, 48, 25));
        g2.setPaint(feltBg);
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(204, 168, 72));
        g2.setStroke(new BasicStroke(4f));
        g2.drawRect(8, 8, w - 16, h - 16);

        GameEngine eng = currentEngine();
        if (eng == null) {
            g2.dispose();
            return;
        }

        DominoTable table = eng.getTable();
        if (table != null && table.isEmpty()) {
            fallbackTableChain.clear();
        }

        List<Player> allPlayers = eng.getAllPlayers();
        Player human = allPlayers.get(0);
        Player leftBot = allPlayers.size() > 1 ? allPlayers.get(1) : eng.getBotPlayer();
        Player topBot = allPlayers.size() > 2 ? allPlayers.get(2) : eng.getBotPlayer();
        Player rightBot = allPlayers.size() > 3 ? allPlayers.get(3) : eng.getBotPlayer();

        if (eng.isRoundFinished() || human == null || human.getHand() == null
                || (previewTile != null && !human.getHand().contains(previewTile))) {
            previewTile = null;
        }

        int turnIdx = eng.getCurrentTurnIndex();

        drawTopPlayerArea(g2, topBot, turnIdx == 2 && !eng.isRoundFinished(), w);
        drawSidePlayerArea(g2, leftBot, turnIdx == 1 && !eng.isRoundFinished(), 20, h / 2 - 115, true);
        drawSidePlayerArea(g2, rightBot, turnIdx == 3 && !eng.isRoundFinished(), w - 115, h / 2 - 115, false);

        g2.setColor(new Color(220, 238, 224));
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        String endsText = (table == null || table.isEmpty())
                ? "4 Pemain (7 Kartu/Pemain)  •  Ujung Kiri: [-]  |  Ujung Kanan: [-]"
                : String.format("4 Pemain  •  Ujung Kiri: [%d]  |  Ujung Kanan: [%d]", table.getLeftEnd(), table.getRightEnd());
        FontMetrics endFm = g2.getFontMetrics();
        g2.drawString(endsText, (w - endFm.stringWidth(endsText)) / 2, 108);

        int zoneW = 86;
        int zoneH = 62;
        int centerY = h / 2 - zoneH / 2;
        leftDropZone = new Rectangle(132, centerY, zoneW, zoneH);
        rightDropZone = new Rectangle(w - zoneW - 132, centerY, zoneW, zoneH);

        DominoEntity activeTile = draggedTile != null ? draggedTile : previewTile;
        boolean highlightDrop = activeTile != null && eng.isHumanTurn() && !eng.isRoundFinished();
        drawDropZone(g2, leftDropZone, "KIRI", highlightDrop && canAcceptDrop(activeTile, "LEFT"));
        drawDropZone(g2, rightDropZone, "KANAN", highlightDrop && canAcceptDrop(activeTile, "RIGHT"));

        drawCenterTableStage(g2, table, w, h);

        int rackTopY = h - 128;
        g2.setColor(eng.isHumanTurn() && !eng.isRoundFinished() ? new Color(255, 232, 125) : new Color(225, 240, 228));
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        String turnLabel = eng.isRoundFinished()
                ? "Ronde Selesai"
                : (isPausedSafe() ? "Dijeda" : (eng.isHumanTurn() ? "Giliran Kamu (Geser kartu ke KIRI/KANAN)" : "Menunggu giliran lawan..."));
        String bottomHeader = String.format("%s | Kartu: %d | Skor: %d (%s)",
                human.getName(), human.getHand().size(), human.getScore(), turnLabel);
        g2.drawString(bottomHeader, 24, rackTopY - 12);

        drawHumanHandRack(g2, human.getHand(), w, rackTopY);

        if (draggedTile != null && dragCurrentPoint != null) {
            int cardW = 46;
            int cardH = 84;
            int dx = dragCurrentPoint.x - dragOffset.x;
            int dy = dragCurrentPoint.y - dragOffset.y;
            drawVerticalTile(g2, draggedTile, dx, dy, cardW, cardH, true);
        }

        g2.dispose();
    }

    private void drawTopPlayerArea(Graphics2D g2, Player bot, boolean isTurn, int panelW) {
        int count = bot.getHand() != null ? bot.getHand().size() : 0;
        g2.setColor(isTurn ? new Color(255, 232, 125) : new Color(240, 246, 241));
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        String label = String.format("%s | Kartu: %d | Skor: %d%s",
                bot.getName(), count, bot.getScore(), isTurn ? " [GILIRAN]" : "");
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(label, (panelW - fm.stringWidth(label)) / 2, 28);

        if (count <= 0) {
            return;
        }
        int cardW = 28;
        int cardH = 44;
        int gap = 6;
        int totalW = count * cardW + (count - 1) * gap;
        int startX = (panelW - totalW) / 2;
        for (int i = 0; i < count; i++) {
            drawFaceDownTile(g2, startX + i * (cardW + gap), 36, cardW, cardH);
        }
    }

    private void drawSidePlayerArea(Graphics2D g2, Player bot, boolean isTurn, int x, int startY, boolean leftSide) {
        int count = bot.getHand() != null ? bot.getHand().size() : 0;
        g2.setColor(isTurn ? new Color(255, 232, 125) : new Color(240, 246, 241));
        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        g2.drawString(bot.getName(), x, startY - 18);
        g2.drawString("Kartu: " + count + " | Skor: " + bot.getScore(), x, startY - 4);

        int cardW = 42;
        int cardH = 24;
        int gap = 5;
        int cardX = leftSide ? x + 8 : x + 42;
        for (int i = 0; i < count; i++) {
            drawFaceDownTile(g2, cardX, startY + 6 + i * (cardH + gap), cardW, cardH);
        }
    }

    private void drawFaceDownTile(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fillRoundRect(x + 2, y + 3, w, h, 7, 7);

        g2.setColor(new Color(248, 245, 235));
        g2.fillRoundRect(x, y, w, h, 7, 7);

        g2.setColor(new Color(35, 40, 38));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawRoundRect(x, y, w, h, 7, 7);

        g2.setColor(new Color(142, 36, 36));
        g2.fillRoundRect(x + 4, y + 4, w - 8, h - 8, 5, 5);
    }

    private void drawDropZone(Graphics2D g2, Rectangle rect, String label, boolean validTarget) {
        g2.setColor(validTarget ? new Color(250, 214, 90, 105) : new Color(255, 255, 255, 28));
        g2.fillRoundRect(rect.x, rect.y, rect.width, rect.height, 12, 12);

        g2.setColor(validTarget ? new Color(255, 224, 102) : new Color(180, 215, 192, 140));
        g2.setStroke(new BasicStroke(validTarget ? 2.5f : 1.5f));
        g2.drawRoundRect(rect.x, rect.y, rect.width, rect.height, 12, 12);

        g2.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        int tx = rect.x + (rect.width - fm.stringWidth(label)) / 2;
        int ty = rect.y + (rect.height + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(label, tx, ty);
    }

    /**
     * Menggambar rantai kartu domino ular secara berurutan dan menempel rapat:
     * baris pertama berjalan ke kanan, lalu berbelok ke bawah/atas dan kembali ke kiri
     * secara berurutan, dengan ukuran kartu yang otomatis menyesuaikan ruang meja.
     */
    private void drawCenterTableStage(Graphics2D g2, DominoTable table, int panelW, int panelH) {
        List<DominoEntity> placedTiles = resolveBoardTiles(table);
        int centerY = panelH / 2 - 14;

        if (placedTiles != null && !placedTiles.isEmpty()) {
            int leftLimit = 236;
            int rightLimit = Math.max(leftLimit + 180, panelW - 236);
            int topLimit = 132;
            int bottomLimit = Math.max(topLimit + 120, panelH - 165);
            int usableW = rightLimit - leftLimit;

            int count = placedTiles.size();
            double scale = 1.0;
            if (count > 10) {
                scale = Math.max(0.70, (double) usableW / (count * 44.0));
            }

            int hW = Math.max(36, (int) Math.round(48 * scale));
            int hH = Math.max(20, (int) Math.round(26 * scale));
            int vW = hH;
            int vH = hW;
            int gap = 1;

            int maxCols = Math.max(4, usableW / (hW + gap));
            int firstCount = Math.min(count, maxCols);
            int startX = leftLimit + (usableW - firstCount * (hW + gap)) / 2;
            int endX = startX + firstCount * (hW + gap) - gap;

            int x = startX;
            int y = centerY - hH / 2;
            int dirX = 1;
            int dirY = 1;
            int segCount = 0;

            for (int i = 0; i < count; i++) {
                DominoEntity tile = placedTiles.get(i);
                drawHorizontalTile(g2, tile, x, y, hW, hH);
                segCount++;

                if (i + 1 >= count) {
                    break;
                }

                int nextX = x + dirX * (hW + gap);
                boolean reachedRowEnd = (dirX == 1 && nextX + hW > endX)
                        || (dirX == -1 && nextX < startX)
                        || (segCount >= maxCols);

                if (!reachedRowEnd) {
                    x = nextX;
                } else {
                    // Kartu berikutnya menjadi kartu belokan vertikal menempel di ujung baris
                    i++;
                    if (i >= count) {
                        break;
                    }
                    int vx = dirX == 1 ? (x + hW - vW) : x;
                    if (dirY == 1 && y + hH + gap + vH > bottomLimit) {
                        dirY = -1;
                    } else if (dirY == -1 && y - gap - vH < topLimit) {
                        dirY = 1;
                    }
                    int vy = dirY == 1 ? (y + hH + gap) : (y - gap - vH);
                    drawVerticalTile(g2, placedTiles.get(i), vx, vy, vW, vH, false);

                    if (i + 1 >= count) {
                        break;
                    }

                    // Balik arah horizontal secara berurutan tepat menempel di sisi kartu belokan
                    dirX = -dirX;
                    segCount = 0;
                    y = dirY == 1 ? (vy + vH + gap) : (vy - gap - hH);
                    x = dirX == -1 ? (vx + vW - hW) : vx;
                }
            }
            return;
        }

        if (previewTile != null) {
            int previewW = 54;
            int previewH = 98;
            int px = (panelW - previewW) / 2;
            int py = centerY - previewH / 2;
            drawVerticalTile(g2, previewTile, px, py, previewW, previewH, draggedTile != null);
            return;
        }

        g2.setColor(new Color(220, 238, 224));
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        String info = "Geser kartu pembuka ke zona KIRI atau KANAN untuk memulai";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(info, (panelW - fm.stringWidth(info)) / 2, centerY);
    }

    private void drawHumanHandRack(Graphics2D g2, List<DominoEntity> hand, int panelW, int topY) {
        displayedHandBounds.clear();
        displayedHandTiles.clear();

        if (hand == null || hand.isEmpty()) {
            return;
        }

        int count = hand.size();
        int cardW = 46;
        int cardH = 84;
        int gap = 12;

        int totalW = count * cardW + (count - 1) * gap;
        int startX = (panelW - totalW) / 2;

        for (int i = 0; i < count; i++) {
            DominoEntity tile = hand.get(i);
            int x = startX + i * (cardW + gap);
            Rectangle bounds = new Rectangle(x, topY, cardW, cardH);
            displayedHandBounds.add(bounds);
            displayedHandTiles.add(tile);
            if (tile == draggedTile) {
                continue;
            }
            drawVerticalTile(g2, tile, x, topY, cardW, cardH, false);
        }
    }

    private void drawHorizontalTile(Graphics2D g2, DominoEntity tile, int x, int y, int w, int h) {
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fillRoundRect(x + 1, y + 2, w, h, 7, 7);

        boolean isDouble = tile.getLeftValue() == tile.getRightValue();
        g2.setColor(isDouble ? new Color(252, 241, 198) : new Color(253, 253, 251));
        g2.fillRoundRect(x, y, w, h, 7, 7);

        g2.setColor(new Color(32, 36, 34));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawRoundRect(x, y, w, h, 7, 7);

        int midX = x + w / 2;
        g2.drawLine(midX, y + 4, midX, y + h - 4);

        drawPipsInBox(g2, tile.getLeftValue(), x + 3, y + 3, w / 2 - 4, h - 6);
        drawPipsInBox(g2, tile.getRightValue(), midX + 1, y + 3, w / 2 - 4, h - 6);
    }

    private void drawVerticalTile(Graphics2D g2, DominoEntity tile, int x, int y, int w, int h, boolean lifted) {
        g2.setColor(new Color(0, 0, 0, lifted ? 110 : 65));
        g2.fillRoundRect(x + (lifted ? 4 : 1), y + (lifted ? 6 : 2), w, h, 8, 8);

        boolean isDouble = tile.getLeftValue() == tile.getRightValue();
        g2.setColor(isDouble ? new Color(252, 241, 198) : new Color(253, 253, 251));
        g2.fillRoundRect(x, y, w, h, 8, 8);

        g2.setColor(lifted ? new Color(214, 152, 24) : new Color(32, 36, 34));
        g2.setStroke(new BasicStroke(lifted ? 2.4f : 1.4f));
        g2.drawRoundRect(x, y, w, h, 8, 8);

        int midY = y + h / 2;
        g2.drawLine(x + 4, midY, x + w - 4, midY);

        drawPipsInBox(g2, tile.getLeftValue(), x + 3, y + 3, w - 6, h / 2 - 4);
        drawPipsInBox(g2, tile.getRightValue(), x + 3, midY + 1, w - 6, h / 2 - 4);
    }

    private void drawPipsInBox(Graphics2D g2, int pips, int bx, int by, int bw, int bh) {
        if (pips <= 0) {
            return;
        }
        int r = Math.max(2, Math.min(bw, bh) / 7);
        int cx = bx + bw / 2;
        int cy = by + bh / 2;
        int lx = bx + bw / 4;
        int rx = bx + (bw * 3) / 4;
        int ty = by + bh / 4;
        int by2 = by + (bh * 3) / 4;

        g2.setColor(pips == 6 ? new Color(178, 34, 34) : new Color(24, 28, 26));

        if (pips == 1 || pips == 3 || pips == 5) {
            fillPip(g2, cx, cy, r);
        }
        if (pips >= 2) {
            fillPip(g2, lx, ty, r);
            fillPip(g2, rx, by2, r);
        }
        if (pips >= 4) {
            fillPip(g2, rx, ty, r);
            fillPip(g2, lx, by2, r);
        }
        if (pips == 6) {
            fillPip(g2, lx, cy, r);
            fillPip(g2, rx, cy, r);
        }
    }

    private void fillPip(Graphics2D g2, int cx, int cy, int r) {
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
    }
}