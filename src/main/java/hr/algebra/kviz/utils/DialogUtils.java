package hr.algebra.kviz.utils;

import javafx.scene.control.Alert;

public final class DialogUtils {

    private DialogUtils() {
    }

    public static void showInformation(String title, String message) {
        show(Alert.AlertType.INFORMATION, title, message);
    }

    public static void showError(String title, String message) {
        show(Alert.AlertType.ERROR, title, message);
    }

    /** Dijalog se prikazuje bez blokiranja ({@code show()}), pa ga je sigurno otvoriti i iz listenera. */
    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }
}
