package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.GamePhase;
import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.model.QuizGame;
import hr.algebra.kviz.network.ConnectionStatus;

/** Tekstovi koje sučelje prikazuje; izračunavaju se iz modela, pa ih bindingi sami osvježavaju. */
final class QuizTexts {

    private final QuizGame game;
    private final PlayerType playerType;

    QuizTexts(QuizGame game, PlayerType playerType) {
        this.game = game;
        this.playerType = playerType;
    }

    String questionNumber() {
        if (!game.isInProgress()) {
            return "";
        }
        return "Pitanje %d/%d · %s".formatted(game.questionIndexProperty().get() + 1, game.questionCount(),
                game.currentQuestionProperty().get().getCategory());
    }

    String question(boolean connected) {
        return switch (game.phaseProperty().get()) {
            case NOT_STARTED -> connected ? "Pokreni igru: Igra → Nova igra" : "Čekam protivnika…";
            case FINISHED -> "Kraj igre! " + finalResult();
            case ANSWERING, WAITING_FOR_OPPONENT, REVEALED -> game.currentQuestionProperty().get().getText();
        };
    }

    String time() {
        GamePhase phase = game.phaseProperty().get();
        boolean running = phase == GamePhase.ANSWERING || phase == GamePhase.WAITING_FOR_OPPONENT;
        return running ? "Vrijeme: " + game.secondsLeftProperty().get() : "";
    }

    String score() {
        if (!playerType.isNetworked()) {
            return "Bodovi: " + game.player1ScoreProperty().get();
        }
        return "Igrač 1: %d   Igrač 2: %d".formatted(game.player1ScoreProperty().get(), game.player2ScoreProperty().get());
    }

    String result() {
        return switch (game.phaseProperty().get()) {
            case WAITING_FOR_OPPONENT -> "Odgovor je zabilježen. Čekam protivnika…";
            case REVEALED -> revealedResult();
            case NOT_STARTED, ANSWERING, FINISHED -> "";
        };
    }

    String status(ConnectionStatus status) {
        if (!playerType.isNetworked()) {
            return "Igra za jednog igrača";
        }
        return playerType.label() + " · " + status.message();
    }

    String finalResult() {
        int mine = playerType == PlayerType.PLAYER_2
                ? game.player2ScoreProperty().get() : game.player1ScoreProperty().get();
        int opponent = playerType == PlayerType.PLAYER_2
                ? game.player1ScoreProperty().get() : game.player2ScoreProperty().get();
        if (!playerType.isNetworked()) {
            return "Osvojio si %d bodova.".formatted(mine);
        }
        if (mine == opponent) {
            return "Neriješeno %d : %d.".formatted(mine, opponent);
        }
        return (mine > opponent ? "Pobijedio si %d : %d!" : "Izgubio si %d : %d.").formatted(mine, opponent);
    }

    /** Rezultat se prikazuje tek kad su odgovorila oba igrača, i to obojici u isto vrijeme. */
    private String revealedResult() {
        GameMove mine = game.myMove();
        String correctAnswer = game.currentQuestionProperty().get().getCorrectAnswer();
        if (!playerType.isNetworked()) {
            return mine.correct() ? "Točno! +" + mine.points() : "Netočno. Točan odgovor: " + correctAnswer;
        }
        String opponent = game.opponentMove().map(QuizTexts::describe).orElse("-");
        return "Točan odgovor: %s%nTi: %s%nProtivnik: %s".formatted(correctAnswer, describe(mine), opponent);
    }

    private static String describe(GameMove move) {
        return "%s %s (+%d)".formatted(move.answer(), move.correct() ? "✓" : "✗", move.points());
    }
}
