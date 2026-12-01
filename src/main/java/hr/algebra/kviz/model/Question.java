package hr.algebra.kviz.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * Bazna klasa svih pitanja. Podklase određuju koji su odgovori ponuđeni i koji je točan.
 * {@code sealed} znači da osim navedenih podklasa ne može postojati nijedna druga.
 */
public abstract sealed class Question implements Serializable permits MultipleChoiceQuestion, TrueFalseQuestion {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String text;
    private final String category;

    protected Question(String text, String category) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Pitanje mora imati tekst");
        }
        this.text = text;
        this.category = category == null ? "" : category;
    }

    public String getText() {
        return text;
    }

    public String getCategory() {
        return category;
    }

    public abstract List<String> getOptions();

    public abstract String getCorrectAnswer();

    public boolean isCorrect(String answer) {
        return getCorrectAnswer().equals(answer);
    }

    /** Dva pitanja su jednaka ako imaju isti tekst, kategoriju, ponuđene i točan odgovor. */
    @Override
    public boolean equals(Object other) {
        return other instanceof Question question && getClass() == question.getClass()
                && text.equals(question.text) && category.equals(question.category)
                && getOptions().equals(question.getOptions()) && getCorrectAnswer().equals(question.getCorrectAnswer());
    }

    @Override
    public int hashCode() {
        return Objects.hash(text, category, getOptions(), getCorrectAnswer());
    }
}
