package hr.algebra.kviz.model;

import java.io.Serializable;
import java.util.List;

/**
 * Snimka stanja igre koja se može serijalizirati: sprema se na disk (Spremi/Učitaj), a igrač koji
 * pokrene novu igru šalje je protivniku, kako bi oba igrača imala ista pitanja.
 * Kod deserijalizacije recorda uvijek se poziva kanonski konstruktor, pa provjere vrijede i za
 * podatke učitane iz datoteke ili primljene s mreže.
 */
public record GameState(List<Question> questions, int questionIndex, int secondsPerQuestion,
                        int player1Score, int player2Score) implements Serializable {

    public GameState {
        if (questions == null || questions.isEmpty()) {
            throw new IllegalArgumentException("Igra mora imati barem jedno pitanje");
        }
        if (questionIndex < 0 || questionIndex > questions.size()) {
            throw new IllegalArgumentException("Neispravan redni broj pitanja: " + questionIndex);
        }
        if (secondsPerQuestion <= 0 || player1Score < 0 || player2Score < 0) {
            throw new IllegalArgumentException("Vrijeme po pitanju i bodovi ne smiju biti negativni");
        }
        questions = List.copyOf(questions);
    }
}
