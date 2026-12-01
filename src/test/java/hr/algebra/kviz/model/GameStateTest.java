package hr.algebra.kviz.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GameStateTest {

    private static final Question QUESTION = new TrueFalseQuestion("Tvrdnja", "Kategorija", true);

    @Test
    void rejectsGameWithoutQuestions() {
        List<Question> noQuestions = List.of();
        assertThrows(IllegalArgumentException.class, () -> new GameState(noQuestions, 0, 10, 0, 0));
    }

    @Test
    void rejectsInvalidQuestionIndex() {
        List<Question> questions = List.of(QUESTION);
        assertThrows(IllegalArgumentException.class, () -> new GameState(questions, 2, 10, 0, 0));
    }

    @Test
    void playerTypeIsReadFromArguments() {
        assertEquals(PlayerType.SINGLE_PLAYER, PlayerType.fromArgs(List.of()));
        assertEquals(PlayerType.PLAYER_2, PlayerType.fromArgs(List.of("player_2")));
        List<String> wrong = List.of("PLAYER_3");
        assertThrows(IllegalArgumentException.class, () -> PlayerType.fromArgs(wrong));
    }
}
