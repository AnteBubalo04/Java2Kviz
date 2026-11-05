package hr.algebra.kviz.model;

import lombok.Getter;

import java.util.List;

/**
 * Pitanje s četiri ponuđena odgovora od kojih je jedan točan.
 */
@Getter
public class MultipleChoiceQuestion extends Question {

    private List<String> options;
    private String correctAnswer;

    public MultipleChoiceQuestion(String text, String category, List<String> options, String correctAnswer) {
        super(text, category);
        this.options = options;
        this.correctAnswer = correctAnswer;
    }
}
