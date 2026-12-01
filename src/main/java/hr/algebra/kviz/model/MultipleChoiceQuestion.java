package hr.algebra.kviz.model;

import java.io.Serial;
import java.util.List;

/** Pitanje s više ponuđenih odgovora od kojih je jedan točan. */
public final class MultipleChoiceQuestion extends Question {

    @Serial
    private static final long serialVersionUID = 1L;

    private final List<String> options;
    private final String correctAnswer;

    public MultipleChoiceQuestion(String text, String category, List<String> options, String correctAnswer) {
        super(text, category);
        if (options == null || !options.contains(correctAnswer)) {
            throw new IllegalArgumentException("Točan odgovor mora biti među ponuđenima: " + text);
        }
        this.options = List.copyOf(options);
        this.correctAnswer = correctAnswer;
    }

    @Override
    public List<String> getOptions() {
        return options;
    }

    @Override
    public String getCorrectAnswer() {
        return correctAnswer;
    }
}
