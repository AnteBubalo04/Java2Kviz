package hr.algebra.kviz.model;

/** Postavke igre koje se čitaju iz xml/gameConfiguration.xml i zapisuju u nju. */
public record GameConfiguration(int questionsPerGame, int secondsPerQuestion) {

    public static final GameConfiguration DEFAULT = new GameConfiguration(10, 15);

    public GameConfiguration {
        if (questionsPerGame <= 0 || secondsPerQuestion <= 0) {
            throw new IllegalArgumentException("Broj pitanja i vrijeme po pitanju moraju biti veći od 0");
        }
    }
}
