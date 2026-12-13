package com.domino2d.model;

import com.domino2d.exception.InvalidDominoMoveException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mesin inti permainan Domino 2D untuk 4 pemain (1 Manusia + 3 Bot)
 * dengan pembagian 7 kartu sama rata per pemain (total 28 kartu).
 */
public class GameEngine implements Serializable {
    private static final long serialVersionUID = 4L;
    public static final int TOTAL_PLAYERS = 4;
    public static final int TILES_PER_PLAYER = 7;

    private DominoTable table;
    private final List<Player> players;
    private final List<DominoEntity> boneyard;
    private final int difficultyLevel;

    private int currentTurnIndex;
    private int consecutivePasses;
    private boolean roundFinished;
    private String lastStatusMessage;

    public GameEngine(String humanPlayerName, int difficultyLevel) {
        this.difficultyLevel = Math.max(1, Math.min(3, difficultyLevel));
        this.table = new DominoTable();
        this.players = new ArrayList<>();
        this.boneyard = new ArrayList<>();

        String cleanName = (humanPlayerName == null || humanPlayerName.trim().isEmpty())
                ? "Pemain 1"
                : humanPlayerName.trim();

        this.players.add(new HumanPlayer(cleanName));
        this.players.add(new BotPlayer("Bot Kiri"));
        this.players.add(new BotPlayer("Bot Atas"));
        this.players.add(new BotPlayer("Bot Kanan"));

        startNewRound();
    }

    public synchronized void startNewRound() {
        table = new DominoTable();
        boneyard.clear();
        for (Player p : players) {
            p.clearHand();
        }

        List<DominoEntity> deck = DominoTable.buildShuffledDeck();
        int idx = 0;
        for (int round = 0; round < TILES_PER_PLAYER; round++) {
            for (int pIndex = 0; pIndex < TOTAL_PLAYERS; pIndex++) {
                if (idx < deck.size()) {
                    players.get(pIndex).addTile(deck.get(idx++));
                }
            }
        }
        while (idx < deck.size()) {
            boneyard.add(deck.get(idx++));
        }

        currentTurnIndex = determineStartingPlayerIndex();
        consecutivePasses = 0;
        roundFinished = false;
        lastStatusMessage = "Ronde dimulai! Setiap pemain mendapat " + TILES_PER_PLAYER
                + " kartu. Giliran pertama: " + players.get(currentTurnIndex).getName() + ".";
    }

    private int determineStartingPlayerIndex() {
        int bestPlayer = 0;
        int highestDouble = -1;
        for (int i = 0; i < players.size(); i++) {
            for (DominoEntity tile : players.get(i).getHand()) {
                if (tile.getLeftValue() == tile.getRightValue() && tile.getLeftValue() > highestDouble) {
                    highestDouble = tile.getLeftValue();
                    bestPlayer = i;
                }
            }
        }
        return bestPlayer;
    }

    public synchronized DominoTable getTable() {
        return table;
    }

    public synchronized Player getHumanPlayer() {
        return players.get(0);
    }

    public synchronized Player getBotPlayer() {
        return players.get(1);
    }

    public synchronized List<Player> getAllPlayers() {
        return Collections.unmodifiableList(players);
    }

    public synchronized int getCurrentTurnIndex() {
        return currentTurnIndex;
    }

    public synchronized int getDifficultyLevel() {
        return difficultyLevel;
    }

    public synchronized int getBoneyardCount() {
        return boneyard.size();
    }

    public synchronized boolean isHumanTurn() {
        return !roundFinished && currentTurnIndex == 0;
    }

    public synchronized boolean isRoundFinished() {
        return roundFinished;
    }

    public synchronized String getLastStatusMessage() {
        return lastStatusMessage;
    }

    public synchronized void playHumanMove(DominoEntity tile, String side) throws InvalidDominoMoveException {
        if (roundFinished) {
            throw new InvalidDominoMoveException("Ronde sudah selesai. Mulai ronde baru terlebih dahulu.");
        }
        if (currentTurnIndex != 0) {
            throw new InvalidDominoMoveException("Belum giliranmu. Tunggu giliran pemain lain selesai.");
        }
        Player human = getHumanPlayer();
        if (tile == null || !human.getHand().contains(tile)) {
            throw new InvalidDominoMoveException("Kartu tidak ditemukan di tangan pemain.");
        }
        if (!canPlaceTileOnSide(tile, side)) {
            throw new InvalidDominoMoveException("Angka kartu tidak cocok dengan ujung papan " + side + ".");
        }

        placeTileOnTable(tile, side);
        human.removeTile(tile);
        consecutivePasses = 0;
        lastStatusMessage = human.getName() + " memasang [" + tile.getLeftValue() + "|" + tile.getRightValue() + "].";

        if (human.getHand().isEmpty()) {
            finishRoundWithWinner(human);
            return;
        }
        advanceTurnSkippingBlockedPlayers();
    }

    public synchronized void drawTileForHuman() throws InvalidDominoMoveException {
        if (roundFinished) {
            throw new InvalidDominoMoveException("Ronde sudah selesai.");
        }
        if (currentTurnIndex != 0) {
            throw new InvalidDominoMoveException("Bukan giliranmu saat ini.");
        }
        Player human = getHumanPlayer();
        if (hasAnyValidMove(human)) {
            throw new InvalidDominoMoveException("Kamu masih memiliki kartu yang cocok untuk dimainkan.");
        }
        if (!boneyard.isEmpty()) {
            DominoEntity drawn = boneyard.remove(0);
            human.addTile(drawn);
            lastStatusMessage = human.getName() + " mengambil 1 kartu dari sisa tumpukan.";
            if (!hasAnyValidMove(human)) {
                consecutivePasses++;
                advanceTurnSkippingBlockedPlayers();
            }
        } else {
            lastStatusMessage = human.getName() + " tidak punya kartu cocok (Lewat/Pass).";
            consecutivePasses++;
            advanceTurnSkippingBlockedPlayers();
        }
    }

    public synchronized void stepBotTurn() {
        if (roundFinished || currentTurnIndex == 0) {
            return;
        }
        Player activeBot = players.get(currentTurnIndex);
        DominoEntity chosenTile = null;
        String chosenSide = "RIGHT";

        for (DominoEntity candidate : activeBot.getHand()) {
            if (table.isEmpty() || canPlaceTileOnSide(candidate, "RIGHT")) {
                chosenTile = candidate;
                chosenSide = "RIGHT";
                break;
            }
            if (canPlaceTileOnSide(candidate, "LEFT")) {
                chosenTile = candidate;
                chosenSide = "LEFT";
                break;
            }
        }

        if (chosenTile != null) {
            try {
                placeTileOnTable(chosenTile, chosenSide);
                activeBot.removeTile(chosenTile);
                consecutivePasses = 0;
                lastStatusMessage = activeBot.getName() + " memasang ["
                        + chosenTile.getLeftValue() + "|" + chosenTile.getRightValue() + "].";

                if (activeBot.getHand().isEmpty()) {
                    finishRoundWithWinner(activeBot);
                    return;
                }
            } catch (InvalidDominoMoveException ex) {
                consecutivePasses++;
            }
        } else if (!boneyard.isEmpty()) {
            DominoEntity drawn = boneyard.remove(0);
            activeBot.addTile(drawn);
            lastStatusMessage = activeBot.getName() + " mengambil kartu.";
            try {
                if (canPlaceTileOnSide(drawn, "RIGHT")) {
                    placeTileOnTable(drawn, "RIGHT");
                    activeBot.removeTile(drawn);
                    consecutivePasses = 0;
                } else if (canPlaceTileOnSide(drawn, "LEFT")) {
                    placeTileOnTable(drawn, "LEFT");
                    activeBot.removeTile(drawn);
                    consecutivePasses = 0;
                } else {
                    consecutivePasses++;
                }
            } catch (InvalidDominoMoveException ex) {
                consecutivePasses++;
            }
        } else {
            lastStatusMessage = activeBot.getName() + " tidak ada kartu cocok (Lewat).";
            consecutivePasses++;
        }

        advanceTurnSkippingBlockedPlayers();
    }

    private void advanceTurnSkippingBlockedPlayers() {
        if (roundFinished) {
            return;
        }
        if (consecutivePasses >= TOTAL_PLAYERS) {
            finishBlockedRound();
            return;
        }

        for (int step = 1; step <= TOTAL_PLAYERS; step++) {
            int nextIdx = (currentTurnIndex + step) % TOTAL_PLAYERS;
            Player candidate = players.get(nextIdx);
            if (hasAnyValidMove(candidate) || !boneyard.isEmpty()) {
                currentTurnIndex = nextIdx;
                return;
            }
            consecutivePasses++;
            if (consecutivePasses >= TOTAL_PLAYERS) {
                finishBlockedRound();
                return;
            }
        }
    }

    private boolean hasAnyValidMove(Player player) {
        if (table.isEmpty()) {
            return !player.getHand().isEmpty();
        }
        for (DominoEntity tile : player.getHand()) {
            if (canPlaceTileOnSide(tile, "LEFT") || canPlaceTileOnSide(tile, "RIGHT")) {
                return true;
            }
        }
        return false;
    }

    private boolean canPlaceTileOnSide(DominoEntity tile, String side) {
        if (table.isEmpty()) {
            return true;
        }
        int end = "LEFT".equalsIgnoreCase(side) ? table.getLeftEnd() : table.getRightEnd();
        return tile.getLeftValue() == end || tile.getRightValue() == end;
    }

    private void placeTileOnTable(DominoEntity tile, String side) throws InvalidDominoMoveException {
        if ("LEFT".equalsIgnoreCase(side)) {
            table.placeLeft(tile);
        } else {
            table.placeRight(tile);
        }
    }

    private void finishRoundWithWinner(Player winner) {
        roundFinished = true;
        int bonusPoints = 0;
        for (Player p : players) {
            if (p != winner) {
                for (DominoEntity remaining : p.getHand()) {
                    bonusPoints += Math.max(0, remaining.getLeftValue()) + Math.max(0, remaining.getRightValue());
                }
            }
        }
        int earned = Math.max(10, bonusPoints);
        winner.addScore(earned);
        lastStatusMessage = "Ronde selesai! Pemenang: " + winner.getName() + " (+" + earned + " poin).";
    }

    private void finishBlockedRound() {
        roundFinished = true;
        Player lowestPipPlayer = players.get(0);
        int minPips = Integer.MAX_VALUE;
        int totalRemaining = 0;

        for (Player p : players) {
            int sum = 0;
            for (DominoEntity t : p.getHand()) {
                sum += Math.max(0, t.getLeftValue()) + Math.max(0, t.getRightValue());
            }
            totalRemaining += sum;
            if (sum < minPips) {
                minPips = sum;
                lowestPipPlayer = p;
            }
        }
        int awarded = Math.max(5, totalRemaining - (minPips == Integer.MAX_VALUE ? 0 : minPips));
        lowestPipPlayer.addScore(awarded);
        lastStatusMessage = "Permainan buntu (Gaple)! Pemenang sisa terkecil: "
                + lowestPipPlayer.getName() + " (+" + awarded + " poin).";
    }

    public synchronized Map<String, Integer> getScoreSummary() {
        Map<String, Integer> summary = new LinkedHashMap<>();
        for (Player p : players) {
            summary.put(p.getName(), p.getScore());
        }
        return summary;
    }
}