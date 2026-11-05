package hr.algebra.kviz.utils;

import hr.algebra.kviz.KvizApplication;
import hr.algebra.kviz.exception.GameDataException;
import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.GameState;
import hr.algebra.kviz.model.LoggedInPlayerGameContext;
import hr.algebra.kviz.thread.SaveTheLastGameMoveThread;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class GameUtils {

    private GameUtils() {
    }

    public static final Integer POINTS_FOR_CORRECT_ANSWER = 500;
    public static final Integer MAX_SPEED_BONUS = 500;
    public static final Integer RESULT_DISPLAY_SECONDS = 2;
    private static final String SAVE_GAME_FILE_PATH = "game/save.dat";

    /**
     * Točan odgovor nosi 500 bodova i do 500 bodova bonusa: što je više vremena ostalo, veći je bonus.
     * Netočan odgovor ili isteklo vrijeme nose 0 bodova.
     */
    public static Integer calculatePoints(boolean correct, int secondsLeft, int secondsPerQuestion) {
        if (!correct) {
            return 0;
        }
        return POINTS_FOR_CORRECT_ANSWER + MAX_SPEED_BONUS * secondsLeft / secondsPerQuestion;
    }

    public static void saveGame(GameState gameState) {
        try {
            Files.createDirectories(Path.of(SAVE_GAME_FILE_PATH).getParent());
            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(SAVE_GAME_FILE_PATH))) {
                oos.writeObject(gameState);
            }
        } catch (IOException e) {
            throw new GameDataException("An error occured while saving the game state!", e);
        }
    }

    public static GameState loadGame() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(SAVE_GAME_FILE_PATH))) {
            return (GameState) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new GameDataException("Error occured while loading game state!", e);
        }
    }

    /**
     * Ako je trenutno pitanje već odgovoreno, spremljena igra nastavlja se od sljedećeg pitanja.
     */
    public static GameState generateGameState() {
        LoggedInPlayerGameContext context = KvizApplication.loggedInPlayer;
        int nextQuestionIndex = context.getMyAnswered() ? context.getQuestionIndex() + 1 : context.getQuestionIndex();
        return new GameState(context.getQuestions(), nextQuestionIndex,
                context.getSecondsPerQuestion(), context.getMyScore());
    }

    public static void loadGameState(GameState gameState) {
        LoggedInPlayerGameContext context = KvizApplication.loggedInPlayer;
        context.setQuestions(gameState.getQuestions());
        context.setQuestionIndex(gameState.getQuestionIndex());
        context.setSecondsPerQuestion(gameState.getSecondsPerQuestion());
        context.setMyScore(gameState.getScore());
        context.setOpponentScore(0);
    }

    /**
     * Potez se zapisuje u XML (za replay) i, u zasebnoj dretvi, u .dat datoteku (zadnji potez).
     */
    public static void saveGameMoveWithThread(GameMove gameMove) {
        XmlUtils.saveNewMove(gameMove);
        SaveTheLastGameMoveThread thread = new SaveTheLastGameMoveThread(gameMove);
        Thread saveTheLastGameMoveThreadRunner = new Thread(thread);
        saveTheLastGameMoveThreadRunner.start();
    }

    public static void deleteGameMoves() {
        XmlUtils.deleteGameMoves();
        FileUtils.deleteGameMoveHistory();
    }

    /**
     * Prikazuje poteze zadnje igre jedan po jedan, svake 2 sekunde.
     */
    public static void startReplayGame(List<GameMove> gameMoveList, Label questionLabel, Label resultLabel) {
        AtomicInteger index = new AtomicInteger(0);

        Timeline replayTimeLine = new Timeline(new KeyFrame(Duration.ZERO, e -> {
            GameMove gameMove = gameMoveList.get(index.get());
            questionLabel.setText((gameMove.getQuestionIndex() + 1) + ". " + gameMove.getQuestion());
            resultLabel.setText(gameMove.getPlayerType() + ": " + gameMove.getAnswer()
                    + (Boolean.TRUE.equals(gameMove.getCorrect()) ? " - točno" : " - netočno")
                    + " (+" + gameMove.getPoints() + ")");
            index.set(index.get() + 1);
        }), new KeyFrame(Duration.seconds(2)));

        replayTimeLine.setCycleCount(gameMoveList.size());
        replayTimeLine.play();
    }
}
