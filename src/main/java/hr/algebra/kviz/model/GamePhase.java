package hr.algebra.kviz.model;

/** Faze jednog pitanja: odgovaranje → čekanje protivnika → prikaz rezultata → sljedeće pitanje. */
public enum GamePhase {
    NOT_STARTED, ANSWERING, WAITING_FOR_OPPONENT, REVEALED, FINISHED
}
