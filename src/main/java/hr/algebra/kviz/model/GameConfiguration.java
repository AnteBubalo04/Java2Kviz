package hr.algebra.kviz.model;

import lombok.Data;

/**
 * Postavke igre koje se čitaju iz xml/gameConfiguration.xml i zapisuju u nju.
 */
@Data
public class GameConfiguration {
    private Integer questionsPerGame = 10;
    private Integer secondsPerQuestion = 15;
}
