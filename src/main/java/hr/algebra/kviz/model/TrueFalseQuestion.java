package hr.algebra.kviz.model;

import java.io.Serial;
import java.util.List;

/** Tvrdnja na koju se odgovara s "Točno" ili "Netočno". */
public final class TrueFalseQuestion extends Question {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String TRUE = "Točno";
    public static final String FALSE = "Netočno";

    private final boolean statementTrue;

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
