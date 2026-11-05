package hr.algebra.kviz.thread;

import hr.algebra.kviz.model.GameMove;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class SaveTheLastGameMoveThread extends AbstractTheLastGameMoveThread implements Runnable {

    private GameMove gameMove;

    @Override
    public void run() {
        saveTheLastGameMove(gameMove);
    }
}
