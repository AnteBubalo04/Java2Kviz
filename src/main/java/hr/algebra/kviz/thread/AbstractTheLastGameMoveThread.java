package hr.algebra.kviz.thread;

import hr.algebra.kviz.exception.ConcurrentAccessException;
import hr.algebra.kviz.exception.FileAccessException;
import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.utils.FileUtils;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Zajednička logika za dretve koje pišu i čitaju dat/gameMoves.dat.
 * Datoteku u jednom trenutku smije koristiti samo jedna dretva: ostale čekaju (wait)
 * dok ih dretva koja je završila ne probudi (notifyAll).
 */
public abstract class AbstractTheLastGameMoveThread {

    // sve dretve moraju čekati na istom objektu, zato je lock static
    private static final Object LOCK = new Object();

    protected void saveTheLastGameMove(GameMove gameMove) {
        lockFile();
        try {
            List<GameMove> gameMoves = readGameMoves();
            gameMoves.add(gameMove);

            Files.createDirectories(Path.of(FileUtils.GAME_MOVE_HISTORY_FILE_NAME).getParent());
            try (ObjectOutputStream oos = new ObjectOutputStream(
                    new FileOutputStream(FileUtils.GAME_MOVE_HISTORY_FILE_NAME))) {
                oos.writeObject(gameMoves);
            }
        } catch (IOException e) {
            throw new FileAccessException("Error while saving the last game move!", e);
        } finally {
            unlockFile();
        }
    }

    protected List<GameMove> loadGameMoves() {
        lockFile();
        try {
            return readGameMoves();
        } finally {
            unlockFile();
        }
    }

    private void lockFile() {
        synchronized (LOCK) {
            while (FileUtils.FILE_ACCESS_IN_PROGRESS.get()) {
                try {
                    LOCK.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new ConcurrentAccessException("Waiting during file access attempt failed!", e);
                }
            }
            FileUtils.FILE_ACCESS_IN_PROGRESS.set(true);
        }
    }

    private void unlockFile() {
        synchronized (LOCK) {
            FileUtils.FILE_ACCESS_IN_PROGRESS.set(false);
            LOCK.notifyAll();
        }
    }

    @SuppressWarnings("unchecked")
    private List<GameMove> readGameMoves() {
        List<GameMove> gameMoves = new ArrayList<>();

        if (Files.exists(Path.of(FileUtils.GAME_MOVE_HISTORY_FILE_NAME))) {
            try (ObjectInputStream ois = new ObjectInputStream(
                    new FileInputStream(FileUtils.GAME_MOVE_HISTORY_FILE_NAME))) {
                gameMoves.addAll((List<GameMove>) ois.readObject());
            } catch (IOException | ClassNotFoundException e) {
                throw new FileAccessException("Error while deserializing the game move history file!", e);
            }
        }

        return gameMoves;
    }
}
