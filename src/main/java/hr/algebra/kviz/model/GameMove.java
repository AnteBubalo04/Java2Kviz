package hr.algebra.kviz.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Jedan potez: odgovor igrača na jedno pitanje. Šalje se protivniku preko socketa
 * i zapisuje u XML (replay) i u .dat datoteku (zadnji potez).
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GameMove implements Serializable {
    private PlayerType playerType;
    private Integer questionIndex;
    private String question;
    private String answer;
    private Boolean correct;
    private Integer points;
}
