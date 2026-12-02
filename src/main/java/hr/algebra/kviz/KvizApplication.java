package hr.algebra.kviz;

import hr.algebra.kviz.controller.KvizMainController;
import hr.algebra.kviz.controller.LobbyController;
import hr.algebra.kviz.jndi.ConfigurationKey;
import hr.algebra.kviz.jndi.ConfigurationReader;
import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.rmi.RmiServer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Stage;

import javax.naming.NamingException;
import java.io.IOException;

/**
 * Pokretanje: {@code mvnw javafx:run} (jedan igrač) ili
 * {@code mvnw javafx:run -Djavafx.args=PLAYER_1} / {@code -Djavafx.args=PLAYER_2} (mrežna igra).
 */
public class KvizApplication extends Application {

    private KvizMainController controller;

    @Override
    public void start(Stage stage) throws IOException {
        PlayerType playerType;
        String host;
        int gamePort;
        int rmiPort;
        try {
            playerType = PlayerType.fromArgs(getParameters().getRaw());
            ConfigurationReader configuration = ConfigurationReader.load();
            host = configuration.getString(ConfigurationKey.HOSTNAME);
            gamePort = configuration.getInt(ConfigurationKey.GAME_SERVER_PORT);
            rmiPort = configuration.getInt(ConfigurationKey.RMI_PORT);
        } catch (IllegalArgumentException | IllegalStateException | NamingException | IOException e) {
            showStartupError(e.getMessage());
            return;
        }

        // Igrač 1 je ujedno i RMI poslužitelj (chat i popis igrača), pa nije potreban zaseban program.
        if (playerType == PlayerType.PLAYER_1) {
            RmiServer.start(rmiPort);
        }
        String nickname = askNickname(playerType);

        FXMLLoader fxmlLoader = new FXMLLoader(KvizApplication.class.getResource("MainScreen.fxml"));
        // Kontrolere stvaramo sami i predajemo im ovisnosti kroz konstruktor (umjesto statičkih varijabli).
        fxmlLoader.setControllerFactory(type -> type == LobbyController.class
                ? new LobbyController(playerType, nickname, host, rmiPort)
                : new KvizMainController(getHostServices(), playerType, host, gamePort));
        Scene scene = new Scene(fxmlLoader.load());
        controller = fxmlLoader.getController();
        stage.setTitle("Java2 Kviz — " + playerType.label() + (playerType.isNetworked() ? " (" + nickname + ")" : ""));
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (controller != null) {
            controller.shutdown();
        }
        RmiServer.stop();
    }

    /** Nadimak pod kojim se igrač vidi na popisu igrača i u chatu; bez upisa ostaje "Igrač 1" ili "Igrač 2". */
    private static String askNickname(PlayerType playerType) {
        if (!playerType.isNetworked()) {
            return playerType.label();
        }
        TextInputDialog dialog = new TextInputDialog(playerType.label());
        dialog.setTitle("Java2 Kviz");
        dialog.setHeaderText(null);
        dialog.setContentText("Tvoj nadimak:");
        return dialog.showAndWait().map(String::strip).filter(name -> !name.isEmpty()).orElse(playerType.label());
    }

    private static void showStartupError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Java2 Kviz");
        alert.setHeaderText("Aplikacija nije pokrenuta");
        alert.showAndWait();
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
