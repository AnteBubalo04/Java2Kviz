package hr.algebra.kviz.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuizGameTest {

    private static final Question QUESTION = new TrueFalseQuestion("Zagreb je glavni grad Hrvatske.", "Geografija", true);
    private static final GameState NEW_GAME = new GameState(List.of(QUESTION, QUESTION), 0, 10, 0, 0);

    @Test
    void singlePlayerSeesResultRightAfterAnswering() {
        QuizGame game = new QuizGame(PlayerType.SINGLE_PLAYER);
        game.start(NEW_GAME);

        game.answer(TrueFalseQuestion.TRUE);

        assertEquals(GamePhase.REVEALED, game.phaseProperty().get());
        assertEquals(1000, game.player1ScoreProperty().get());
    }

    @Test
    void resultIsHiddenUntilOpponentAnswers() {
        QuizGame game = new QuizGame(PlayerType.PLAYER_1);
        game.start(NEW_GAME);

        game.answer(TrueFalseQuestion.TRUE);
        assertEquals(GamePhase.WAITING_FOR_OPPONENT, game.phaseProperty().get());
        assertEquals(0, game.player1ScoreProperty().get());

        game.opponentAnswered(new GameMove(PlayerType.PLAYER_2, 0, QUESTION.getText(), TrueFalseQuestion.FALSE, false, 0));
        assertEquals(GamePhase.REVEALED, game.phaseProperty().get());
        assertEquals(1000, game.player1ScoreProperty().get());
        assertEquals(0, game.player2ScoreProperty().get());
    }

    @Test
    void opponentAnswerMayArriveFirst() {
        QuizGame game = new QuizGame(PlayerType.PLAYER_2);
        game.start(NEW_GAME);

        game.opponentAnswered(new GameMove(PlayerType.PLAYER_1, 0, QUESTION.getText(), TrueFalseQuestion.TRUE, true, 900));
        assertEquals(GamePhase.ANSWERING, game.phaseProperty().get());

        game.answer(TrueFalseQuestion.TRUE);
        assertEquals(GamePhase.REVEALED, game.phaseProperty().get());
        assertEquals(900, game.player1ScoreProperty().get());
        assertEquals(1000, game.player2ScoreProperty().get());
    }

    @Test
    void timeRunsOutAndNextQuestionFollows() {
        QuizGame game = new QuizGame(PlayerType.SINGLE_PLAYER);
        game.start(new GameState(List.of(QUESTION, QUESTION), 0, 2, 0, 0));

        assertFalse(game.tick());
        assertTrue(game.tick());
        GameMove move = game.answer(null).orElseThrow();
        assertEquals(GameMove.NO_ANSWER, move.answer());
        assertEquals(0, move.points());

        game.next();
        assertEquals(1, game.questionIndexProperty().get());
        game.answer(TrueFalseQuestion.FALSE);
        game.next();
        assertEquals(GamePhase.FINISHED, game.phaseProperty().get());
    }

    @Test
    void snapshotAfterResultContinuesWithNextQuestion() {
        QuizGame game = new QuizGame(PlayerType.SINGLE_PLAYER);
        game.start(NEW_GAME);
        game.answer(TrueFalseQuestion.TRUE);

        GameState state = game.snapshot().orElseThrow();

        assertEquals(1, state.questionIndex());
        assertEquals(1000, state.player1Score());
    }
}
