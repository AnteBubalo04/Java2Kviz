package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.GameConfiguration;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.GridPane;

import java.util.Optional;

/** Dijalog za promjenu postavki igre (broj pitanja i vrijeme po pitanju). */
final class SettingsDialog {

    private SettingsDialog() {
    }

    static Optional<GameConfiguration> edit(GameConfiguration current) {
        Spinner<Integer> questions = new Spinner<>(1, 50, current.questionsPerGame());
        Spinner<Integer> seconds = new Spinner<>(5, 120, current.secondsPerQuestion());
        GridPane grid = new GridPane(10, 10);
        grid.addRow(0, new Label("Broj pitanja po igri:"), questions);
        grid.addRow(1, new Label("Sekundi po pitanju:"), seconds);

        Dialog<GameConfiguration> dialog = new Dialog<>();
        dialog.setTitle("Postavke");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResultConverter(button -> button == ButtonType.OK
                ? new GameConfiguration(questions.getValue(), seconds.getValue())
                : null);
        return dialog.showAndWait();
    }
}
