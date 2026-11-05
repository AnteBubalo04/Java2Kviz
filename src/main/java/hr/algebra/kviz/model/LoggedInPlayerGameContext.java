package hr.algebra.kviz.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Sve što aplikacija zna o igraču i trenutnoj igri.
 */
@Data
public class LoggedInPlayerGameContext {

    private PlayerType playerType;
    private List<Question> questions = new ArrayList<>();
    private Integer questionIndex = 0;
    private Integer secondsPerQuestion = 15;
    private Integer secondsLeft = 0;
    private Integer myScore = 0;
    private Integer opponentScore = 0;
    private Boolean myAnswered = false;
    private Boolean opponentAnswered = false;
    private Boolean roundFinished = false;

    public Question getCurrentQuestion() {
        return questions.get(questionIndex);
    }

    public boolean isMultiplayer() {
        return playerType != PlayerType.SINGLE_PLAYER;
    }
}
