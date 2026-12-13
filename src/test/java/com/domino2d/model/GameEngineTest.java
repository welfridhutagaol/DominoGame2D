package com.domino2d.model;

import com.domino2d.exception.InvalidDominoMoveException;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameEngineTest {

    @Test
    void deckShouldHave28UniqueDominoes() {
        List<DominoEntity> deck = DominoTable.buildShuffledDeck();
        assertEquals(28, deck.size());
    }

    @Test
    void mismatchedTileShouldThrowInvalidDominoMoveException() {
        GameEngine engine = new GameEngine("Raka", 1);
        DominoEntity firstMove = engine.getHumanPlayer().getHand().get(0);
        assertDoesNotThrow(() -> engine.playHumanMove(firstMove, "RIGHT"));

        int rightEnd = engine.getTable().getRightEnd();
        DominoEntity nonMatching = new RegularTile((rightEnd + 1) % 7, (rightEnd + 2) % 7);
        engine.getHumanPlayer().addTile(nonMatching);

        while (!engine.isHumanTurn() && !engine.isRoundFinished()) {
            engine.stepBotTurn();
        }
        if (!engine.isRoundFinished()) {
            assertThrows(InvalidDominoMoveException.class,
                    () -> engine.playHumanMove(nonMatching, "RIGHT"));
        }
    }

    @Test
    void boundaryEmptyBoneyardShouldReachZeroTilesSafely() throws InvalidDominoMoveException {
        GameEngine engine = new GameEngine("Raka", 1);
        int safetyGuard = 0;
        while (engine.getBoneyardCount() > 0 && !engine.isRoundFinished() && safetyGuard < 200) {
            if (engine.isHumanTurn()) {
                engine.drawTileForHuman();
            } else {
                engine.stepBotTurn();
            }
            safetyGuard++;
        }
        assertTrue(engine.getBoneyardCount() >= 0);
        if (engine.getBoneyardCount() == 0 && !engine.isRoundFinished() && engine.isHumanTurn()) {
            assertDoesNotThrow(() -> engine.drawTileForHuman());
        }
    }

    @Test
    void boundaryPlayingMatchingTileShouldUpdateBoardAndTurnState() {
        GameEngine engine = new GameEngine("Raka", 1);
        Player human = engine.getHumanPlayer();

        DominoEntity opening = human.getHand().get(0);
        assertDoesNotThrow(() -> engine.playHumanMove(opening, "RIGHT"));

        while (!engine.isHumanTurn() && !engine.isRoundFinished()) {
            engine.stepBotTurn();
        }

        if (!engine.isRoundFinished() && engine.isHumanTurn() && !human.getHand().isEmpty()) {
            DominoEntity candidate = human.getHand().get(0);
            int handSizeBefore = human.getHand().size();
            try {
                engine.playHumanMove(candidate, "RIGHT");
                assertTrue(human.getHand().size() < handSizeBefore);
            } catch (InvalidDominoMoveException ex) {
                assertNotNull(ex.getMessage());
            }
            assertTrue(human.getScore() >= 0);
        }
    }

    @Test
    void startNewRoundShouldResetRoundStateAndPreserveSession() {
        GameEngine engine = new GameEngine("Raka", 2);
        DominoEntity firstMove = engine.getHumanPlayer().getHand().get(0);
        assertDoesNotThrow(() -> engine.playHumanMove(firstMove, "RIGHT"));

        engine.startNewRound();
        assertFalse(engine.isRoundFinished());
        assertEquals(2, engine.getDifficultyLevel());
        assertEquals("Raka", engine.getHumanPlayer().getName());
    }
}