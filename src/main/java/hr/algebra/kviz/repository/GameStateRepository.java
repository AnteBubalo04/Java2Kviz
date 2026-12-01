package hr.algebra.kviz.repository;

import hr.algebra.kviz.model.GameState;

import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Spremanje i učitavanje stanja igre serijalizacijom u binarnu datoteku. */
public class GameStateRepository {

    public static final Path DEFAULT_FILE = Path.of("game", "save.dat");

    private final Path file;

    public GameStateRepository() {
        this(DEFAULT_FILE);
    }

    public GameStateRepository(Path file) {
        this.file = file;
    }

    public void save(GameState state) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
            out.writeObject(state);
        }
    }

    /** Vraća prazan {@link Optional} ako spremljena igra ne postoji. */
    public Optional<GameState> load() throws IOException {
        if (Files.notExists(file)) {
            return Optional.empty();
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            if (in.readObject() instanceof GameState state) {
                return Optional.of(state);
            }
            throw new InvalidObjectException("Datoteka " + file + " ne sadrži spremljenu igru");
        } catch (ClassNotFoundException e) {
            throw new IOException("Datoteka " + file + " sadrži nepoznatu klasu", e);
        }
    }
}
