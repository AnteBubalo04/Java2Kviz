package hr.algebra.kviz.model;

import java.util.List;

/**
 * Tvrdnja na koju se odgovara s "Točno" ili "Netočno".
 */
public class TrueFalseQuestion extends Question {

    public static final String TRUE = "Točno";
    public static final String FALSE = "Netočno";

    private boolean statementTrue;

    public TrueFalseQuestion(String text, String category, boolean statementTrue) {
        super(text, category);
        this.statementTrue = statementTrue;
    }

    @Override
    public List<String> getOptions() {
        return List.of(TRUE, FALSE);
    }

    @Override
    public String getCorrectAnswer() {
        return statementTrue ? TRUE : FALSE;
    }
}
