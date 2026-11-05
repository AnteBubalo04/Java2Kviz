package hr.algebra.kviz.model;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * Stanje igre koje se serijalizira: sprema se na disk (Save/Load), a Igrač 1 ga
 * šalje Igraču 2 kad pokrene novu igru, kako bi oba igrača imala ista pitanja.
 */
@Data
@AllArgsConstructor
public class GameState implements Serializable {
    private List<Question> questions;
    private Integer questionIndex;
    private Integer secondsPerQuestion;
    private Integer score;
}
