package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.GameMove;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Prikazuje poteze zadnje igre (iz XML-a) jedan po jedan, svake dvije sekunde, u zasebnom prozoru. */
final class ReplayWindow {

    private ReplayWindow() {
    }

    static void show(List<GameMove> moves) {
        Label label = new Label();
        label.setWrapText(true);
        VBox root = new VBox(label);
        root.setPadding(new Insets(20));
        Stage stage = new Stage();
        stage.setTitle("Replay zadnje igre");
        stage.setScene(new Scene(root, 520, 180));

        AtomicInteger index = new AtomicInteger();
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, _ -> label.setText(describe(moves.get(index.getAndIncrement())))),
                new KeyFrame(Duration.seconds(2)));
        timeline.setCycleCount(moves.size());
        timeline.setOnFinished(_ -> label.setText(label.getText() + "\n\nKraj replaya."));
        stage.setOnHidden(_ -> timeline.stop());
        stage.show();
        timeline.play();
    }

    private static String describe(GameMove move) {
        return "%d. %s%n%s: %s — %s (+%d)".formatted(move.questionIndex() + 1, move.question(), move.player(),
                move.answer(), move.correct() ? "točno" : "netočno", move.points());
    }
}
