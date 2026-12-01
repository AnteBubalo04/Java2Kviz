package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.GamePhase;
import hr.algebra.kviz.model.QuizGame;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.util.Duration;

/**
 * Vrijeme u igri: odbrojavanje sekundi dok pitanje traje i pauza od 3 sekunde nakon prikaza rezultata.
 * Animacije se izvode u JavaFX niti, pa smiju izravno mijenjati model.
 */
final class RoundClock {

    private static final Duration RESULT_DISPLAY_TIME = Duration.seconds(3);

    private final QuizGame game;
    private final Runnable onTimeUp;
    private final Timeline countdown;
    private final PauseTransition revealPause = new PauseTransition(RESULT_DISPLAY_TIME);

    RoundClock(QuizGame game, Runnable onTimeUp) {
        this.game = game;
        this.onTimeUp = onTimeUp;
        this.countdown = new Timeline(new KeyFrame(Duration.seconds(1), _ -> onSecondPassed()));
        countdown.setCycleCount(Animation.INDEFINITE);
        revealPause.setOnFinished(_ -> game.next());
        game.phaseProperty().subscribe(this::onPhaseChanged);
    }

    /** Poziva se kad igra (ponovno) krene, jer faza tada ne mora promijeniti vrijednost. */
    void restart() {
        revealPause.stop();
        countdown.playFromStart();
    }

    void stop() {
        countdown.stop();
        revealPause.stop();
    }

    private void onSecondPassed() {
        if (game.tick()) {
            onTimeUp.run();
        }
    }

    private void onPhaseChanged(GamePhase phase) {
        switch (phase) {
            case ANSWERING -> countdown.playFromStart();
            case REVEALED -> {
                countdown.stop();
                revealPause.playFromStart();
            }
            case FINISHED -> countdown.stop();
            case NOT_STARTED, WAITING_FOR_OPPONENT -> {
                // odbrojavanje se nastavlja dok protivnik ne odgovori
            }
        }
    }
}
