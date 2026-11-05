package hr.algebra.kviz.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.Serializable;
import java.util.List;

/**
 * Bazna klasa svih pitanja. Podklase određuju koji su odgovori ponuđeni i koji je točan.
 */
@Getter
@AllArgsConstructor
public abstract class Question implements Serializable {

    private String text;
    private String category;

    public abstract List<String> getOptions();

    public abstract String getCorrectAnswer();

    public boolean isCorrect(String answer) {
        return getCorrectAnswer().equals(answer);
    }
}
