package hr.algebra.kviz.model;

import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Model igre (MVC): pitanja, bodovi i faza igre. Stanje je u JavaFX properties, pa se sučelje
 * samo osvježava preko bindinga. Rezultat pitanja otkriva se tek kad odgovore OBA igrača.
 */
public class QuizGame {

    public static final int POINTS_FOR_CORRECT_ANSWER = 500;
    public static final int MAX_SPEED_BONUS = 500;

    private final PlayerType me;
    private final ReadOnlyObjectWrapper<GamePhase> phase = new ReadOnlyObjectWrapper<>(GamePhase.NOT_STARTED);
    private final ReadOnlyObjectWrapper<Question> currentQuestion = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyIntegerWrapper questionIndex = new ReadOnlyIntegerWrapper();
    private final ReadOnlyIntegerWrapper secondsLeft = new ReadOnlyIntegerWrapper();
    private final ReadOnlyIntegerWrapper player1Score = new ReadOnlyIntegerWrapper();
    private final ReadOnlyIntegerWrapper player2Score = new ReadOnlyIntegerWrapper();
    /** Odgovori protivnika po rednom broju pitanja: odgovor može stići i prije nego što smo mi odgovorili. */
    private final Map<Integer, GameMove> opponentMoves = new HashMap<>();
    private List<Question> questions = List.of();
    private int secondsPerQuestion = 1;
    private GameMove myMove;

    public QuizGame(PlayerType me) {
        this.me = me;
    }

    public void start(GameState state) {
        questions = state.questions();
        secondsPerQuestion = state.secondsPerQuestion();
        player1Score.set(state.player1Score());
        player2Score.set(state.player2Score());
        opponentMoves.clear();
        showQuestion(state.questionIndex());
    }

    /** Prolazak jedne sekunde. Vraća {@code true} kad je vrijeme isteklo, a ovaj igrač još nije odgovorio. */
    public boolean tick() {
        if (secondsLeft.get() > 0 && isQuestionOpen()) {
            secondsLeft.set(secondsLeft.get() - 1);
        }
        return secondsLeft.get() == 0 && phase.get() == GamePhase.ANSWERING;
    }

    /**
     * Bilježi odgovor ovog igrača ({@code null} = isteklo vrijeme). Rezultat se još ne prikazuje:
     * vraćeni potez šalje se protivniku, a rezultat se otkriva kad stigne i njegov odgovor.
     */
    public Optional<GameMove> answer(String answer) {
        if (phase.get() != GamePhase.ANSWERING) {
            return Optional.empty();
        }
        Question question = currentQuestion.get();
        boolean correct = question.isCorrect(answer);
        int points = correct ? POINTS_FOR_CORRECT_ANSWER + MAX_SPEED_BONUS * secondsLeft.get() / secondsPerQuestion : 0;
        myMove = new GameMove(me, questionIndex.get(), question.getText(),
                answer == null ? GameMove.NO_ANSWER : answer, correct, points);
        phase.set(GamePhase.WAITING_FOR_OPPONENT);
        revealIfEveryoneAnswered();
        return Optional.of(myMove);
    }

    public void opponentAnswered(GameMove move) {
        opponentMoves.put(move.questionIndex(), move);
        revealIfEveryoneAnswered();
    }

    /** Nakon prikaza rezultata prelazi se na sljedeće pitanje (ili na kraj igre). */
    public void next() {
        if (phase.get() == GamePhase.REVEALED) {
            showQuestion(questionIndex.get() + 1);
        }
    }

    /** Stanje za spremanje: ako je rezultat pitanja već prikazan, nastavlja se od sljedećeg pitanja. */
    public Optional<GameState> snapshot() {
        if (phase.get() == GamePhase.NOT_STARTED) {
            return Optional.empty();
        }
        int index = phase.get() == GamePhase.REVEALED ? questionIndex.get() + 1 : questionIndex.get();
        return Optional.of(new GameState(questions, Math.min(index, questions.size()), secondsPerQuestion,
                player1Score.get(), player2Score.get()));
    }

    /** Potezi zadnjeg pitanja (za zapis u XML), prvo vlastiti pa protivnikov. */
    public List<GameMove> roundMoves() {
        List<GameMove> moves = new ArrayList<>();
        moves.add(myMove);
        Optional.ofNullable(opponentMoves.get(questionIndex.get())).ifPresent(moves::add);
        return moves;
    }

    public GameMove myMove() {
        return myMove;
    }

    public Optional<GameMove> opponentMove() {
        return Optional.ofNullable(opponentMoves.get(questionIndex.get()));
    }

    public boolean isInProgress() {
        return phase.get() != GamePhase.NOT_STARTED && phase.get() != GamePhase.FINISHED;
    }

    public int questionCount() {
        return questions.size();
    }

    private void showQuestion(int index) {
        myMove = null;
        questionIndex.set(index);
        if (index >= questions.size()) {
            phase.set(GamePhase.FINISHED);
            return;
        }
        currentQuestion.set(questions.get(index));
        secondsLeft.set(secondsPerQuestion);
        phase.set(GamePhase.ANSWERING);
    }

    private void revealIfEveryoneAnswered() {
        GameMove opponentMove = opponentMoves.get(questionIndex.get());
        if (phase.get() != GamePhase.WAITING_FOR_OPPONENT || (me.isNetworked() && opponentMove == null)) {
            return;
        }
        addPoints(myMove);
        if (opponentMove != null) {
            addPoints(opponentMove);
        }
        phase.set(GamePhase.REVEALED);
    }

    private void addPoints(GameMove move) {
        ReadOnlyIntegerWrapper score = move.player() == PlayerType.PLAYER_2 ? player2Score : player1Score;
        score.set(score.get() + move.points());
    }

    private boolean isQuestionOpen() {
        return phase.get() == GamePhase.ANSWERING || phase.get() == GamePhase.WAITING_FOR_OPPONENT;
    }

    public ReadOnlyObjectProperty<GamePhase> phaseProperty() {
        return phase.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<Question> currentQuestionProperty() {
        return currentQuestion.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty questionIndexProperty() {
        return questionIndex.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty secondsLeftProperty() {
        return secondsLeft.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty player1ScoreProperty() {
        return player1Score.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty player2ScoreProperty() {
        return player2Score.getReadOnlyProperty();
    }
}
