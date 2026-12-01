package hr.algebra.kviz.model;

import java.util.Arrays;
import java.util.List;

public enum PlayerType {
    SINGLE_PLAYER("Jedan igrač"), PLAYER_1("Igrač 1"), PLAYER_2("Igrač 2");

    private final String label;

    PlayerType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /**
     * Tip igrača iz argumenata naredbenog retka. Bez argumenta igra se na jednom računalu,
     * a za nepoznatu vrijednost baca se iznimka s popisom dopuštenih vrijednosti.
     */
    public static PlayerType fromArgs(List<String> args) {
        if (args.isEmpty()) {
            return SINGLE_PLAYER;
        }
        String value = args.getFirst().strip().toUpperCase();
        return Arrays.stream(values())
                .filter(type -> type.name().equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Nepoznat tip igrača \"%s\". Dopuštene vrijednosti: %s"
                        .formatted(args.getFirst(), Arrays.toString(values()))));
    }

    public boolean isNetworked() {
        return this != SINGLE_PLAYER;
    }
}
