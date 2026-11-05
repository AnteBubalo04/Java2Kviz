package hr.algebra.kviz.utils;

import hr.algebra.kviz.thread.ReadTheLastGameMoveThread;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;

public class FileUtils {

    private FileUtils() {
    }

    public static final String GAME_MOVE_HISTORY_FILE_NAME = "dat/gameMoves.dat";
    public static final AtomicBoolean FILE_ACCESS_IN_PROGRESS = new AtomicBoolean(false);

    /**
     * Svakih 5 sekundi pokreće novu dretvu koja čita zadnji potez iz datoteke i prikazuje ga u labeli.
     */
    public static Timeline getTheLastGameMoveRefreshTimeline(Label label) {
        Timeline showTheLastGameMoveTimeline = new Timeline(new KeyFrame(Duration.ZERO, e -> {
            ReadTheLastGameMoveThread thread = new ReadTheLastGameMoveThread(label);
            Thread theLastGameMoveThreadRunner = new Thread(thread);
            theLastGameMoveThreadRunner.start();
        }), new KeyFrame(Duration.seconds(5)));

        showTheLastGameMoveTimeline.setCycleCount(Animation.INDEFINITE);
        return showTheLastGameMoveTimeline;
    }

    public static void deleteGameMoveHistory() {
        new File(GAME_MOVE_HISTORY_FILE_NAME).delete();
    }
}
