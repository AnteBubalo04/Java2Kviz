package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.GamePhase;
import hr.algebra.kviz.model.Question;
import hr.algebra.kviz.model.QuizGame;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.css.PseudoClass;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.concurrent.Callable;

/**
 * Povezuje model igre s ekranom (MVC "view"): tekstovi su bindingi na model, a gumbi za odgovore
 * mijenjaju se kad se promijeni pitanje ili faza igre.
 */
final class QuizView {

    private static final PseudoClass CORRECT = PseudoClass.getPseudoClass("correct");
    private static final PseudoClass WRONG = PseudoClass.getPseudoClass("wrong");

    private final QuizGame game;
    private final NetworkSession networkSession;
    private final Observable[] dependencies;

    QuizView(QuizGame game, NetworkSession networkSession) {
        this.game = game;
        this.networkSession = networkSession;
        this.dependencies = new Observable[]{game.phaseProperty(), game.questionIndexProperty(),
                game.secondsLeftProperty(), game.player1ScoreProperty(), game.player2ScoreProperty(),
                networkSession.statusProperty()};
    }

    /** Tekst koji se sam osvježava kad se promijeni bilo što u modelu ili stanje veze. */
    StringBinding text(Callable<String> text) {
        return Bindings.createStringBinding(text, dependencies);
    }

    /** Gumbi su zaključani dok pitanje ne traje ili dok igrači nisu spojeni. */
    void bindAnswers(VBox answerBox) {
        answerBox.disableProperty().bind(Bindings.createBooleanBinding(
                () -> game.phaseProperty().get() != GamePhase.ANSWERING || !networkSession.isConnected(),
                dependencies));
        game.currentQuestionProperty().subscribe(question -> showOptions(answerBox, question));
        game.phaseProperty().subscribe(phase -> markAnswers(answerBox, phase == GamePhase.REVEALED));
    }

    private static void showOptions(VBox answerBox, Question question) {
        List<Button> buttons = buttons(answerBox);
        List<String> options = question == null ? List.of() : question.getOptions();
        for (int i = 0; i < buttons.size(); i++) {
            boolean used = i < options.size();
            buttons.get(i).setVisible(used);
            buttons.get(i).setManaged(used);
            buttons.get(i).setText(used ? options.get(i) : "");
        }
    }

    /** Nakon otkrivanja rezultata točan odgovor postaje zelen, a krivi odabrani crven (CSS pseudo-klase). */
    private void markAnswers(VBox answerBox, boolean reveal) {
        Question question = game.currentQuestionProperty().get();
        String myAnswer = reveal ? game.myMove().answer() : null;
        for (Button button : buttons(answerBox)) {
            boolean correct = reveal && question.isCorrect(button.getText());
            button.pseudoClassStateChanged(CORRECT, correct);
            button.pseudoClassStateChanged(WRONG, !correct && button.getText().equals(myAnswer));
        }
    }

    private static List<Button> buttons(VBox answerBox) {
        return answerBox.getChildren().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
    }
}
