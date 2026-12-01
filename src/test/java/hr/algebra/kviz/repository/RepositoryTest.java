package hr.algebra.kviz.repository;

import hr.algebra.kviz.model.GameConfiguration;
import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.GameState;
import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.model.Question;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepositoryTest {

    @TempDir
    Path folder;

    @Test
    void allQuestionsAreReadWithSax() throws IOException {
        List<Question> questions = new QuestionRepository().loadAll();
        assertFalse(questions.isEmpty());
        questions.forEach(question -> assertTrue(question.getOptions().contains(question.getCorrectAnswer())));
    }

    @Test
    void gameStateIsSavedAndLoadedWithSerialization() throws IOException {
        GameStateRepository repository = new GameStateRepository(folder.resolve("save.dat"));
        assertTrue(repository.load().isEmpty());

        GameState state = new GameState(new QuestionRepository().loadRandomQuestions(3), 1, 15, 700, 0);
        repository.save(state);

        assertEquals(state, repository.load().orElseThrow());
    }

    @Test
    void configurationIsSavedAndLoadedAsXml() throws IOException {
        GameConfigurationRepository repository = new GameConfigurationRepository(folder.resolve("config.xml"));
        assertEquals(GameConfiguration.DEFAULT, repository.load());

        repository.save(new GameConfiguration(5, 20));

        assertEquals(new GameConfiguration(5, 20), repository.load());
    }

    @Test
    void movesAreAppendedToXmlValidatedByDtd() throws IOException {
        Files.createDirectories(folder.resolve("dtd"));
        Files.copy(Path.of("xml", "dtd", "gameMoves.dtd"), folder.resolve("dtd").resolve("gameMoves.dtd"));
        GameMoveRepository repository = new GameMoveRepository(folder.resolve("moves.xml"));
        GameMove first = new GameMove(PlayerType.PLAYER_1, 0, "Pitanje?", "Odgovor", true, 800);
        GameMove second = new GameMove(PlayerType.PLAYER_2, 0, "Pitanje?", GameMove.NO_ANSWER, false, 0);

        repository.append(List.of(first));
        repository.append(List.of(second));

        assertEquals(List.of(first, second), repository.loadAll());
        repository.close();
    }
}
