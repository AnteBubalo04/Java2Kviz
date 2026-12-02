package hr.algebra.kviz.model;

import java.io.Serializable;

/**
 * Jedan potez: odgovor igrača na jedno pitanje. Šalje se protivniku preko socketa.
 */
public record GameMove(PlayerType player, int questionIndex, String question, String answer,
                       boolean correct, int points) implements Serializable {

    /** Odgovor koji se bilježi kad igraču istekne vrijeme. */
    public static final String NO_ANSWER = "-";
}
