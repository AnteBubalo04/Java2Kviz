package hr.algebra.kviz.thread;

import hr.algebra.kviz.model.GameMove;
import javafx.application.Platform;
import javafx.scene.control.Label;
import lombok.AllArgsConstructor;

import java.util.List;

@AllArgsConstructor
public class ReadTheLastGameMoveThread extends AbstractTheLastGameMoveThread implements Runnable {

    private Label label;

    @Override
    public void run() {
        List<GameMove> gameMoves = loadGameMoves();

        if (!gameMoves.isEmpty()) {
            GameMove lastMove = gameMoves.getLast();
            // sučelje se smije mijenjati samo iz JavaFX dretve
            Platform.runLater(() -> label.setText("Zadnji potez: " + lastMove.getPlayerType()
                    + " -> " + lastMove.getAnswer() + " (" + lastMove.getPoints() + " bodova)"));
        }
    }
}
