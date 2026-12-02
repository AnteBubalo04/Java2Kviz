package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.rmi.RmiClient;
import hr.algebra.kviz.utils.DialogUtils;
import javafx.concurrent.ScheduledService;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.naming.NamingException;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Optional;

/**
 * Kontroler donjeg dijela ekrana (Lobby.fxml): chat i popis igrača koji su online, oboje preko RMI-ja.
 * Radi prije, za vrijeme i nakon igre. U igri za jednog igrača se ne prikazuje.
 */
public class LobbyController {

    private static final Logger log = LoggerFactory.getLogger(LobbyController.class);

    @FXML
    private HBox lobbyRoot;
    @FXML
    private TextArea messagesArea;
    @FXML
    private TextField messageField;
    @FXML
    private Button sendButton;
    @FXML
    private ListView<String> playersList;

    private final PlayerType playerType;
    private final String nickname;
    private final RmiClient client;
    /** Svake sekunde u pozadinskoj niti dohvaća poruke i igrače, a rezultat prikazuje u JavaFX niti. */
    private final ScheduledService<RmiClient.Update> refresher = new ScheduledService<>() {
        @Override
        protected Task<RmiClient.Update> createTask() {
            return new Task<>() {
                @Override
                protected RmiClient.Update call() throws NamingException, RemoteException {
                    return client.fetch();
                }
            };
        }
    };

    public LobbyController(PlayerType playerType, String nickname, String host, int rmiPort) {
        this.playerType = playerType;
        this.nickname = nickname;
        this.client = new RmiClient(host, rmiPort, nickname);
    }

    @FXML
    private void initialize() {
        lobbyRoot.setVisible(playerType.isNetworked());
        lobbyRoot.setManaged(playerType.isNetworked());
        if (playerType.isNetworked()) {
            refresher.setPeriod(Duration.seconds(1));
            refresher.setOnSucceeded(_ -> show(refresher.getValue()));
            refresher.setOnFailed(_ -> showDisconnected());
            refresher.start();
        }
    }

    @FXML
    private void send() {
        String text = messageField.getText().strip();
        if (!text.isEmpty()) {
            sendMessage(text);
            messageField.clear();
        }
    }

    /**
     * Odabir suigrača s popisa igrača koji su online. U igri za jednog igrača suigrač nije potreban,
     * pa se vraća prazan tekst. Ako igrač odustane ili nitko nije online, vraća prazan Optional.
     */
    public Optional<String> chooseOpponent() {
        if (!playerType.isNetworked()) {
            return Optional.of("");
        }
        List<String> others = playersList.getItems().stream().filter(player -> !player.equals(nickname)).toList();
        if (others.isEmpty()) {
            DialogUtils.showInformation("Odabir suigrača", "Nijedan drugi igrač nije online.");
            return Optional.empty();
        }
        ChoiceDialog<String> dialog = new ChoiceDialog<>(others.getFirst(), others);
        dialog.setTitle("Odabir suigrača");
        dialog.setHeaderText(null);
        dialog.setContentText("Igraj protiv:");
        Optional<String> opponent = dialog.showAndWait();
        opponent.ifPresent(name -> sendMessage("pokrenuo je igru sa suigračem " + name));
        return opponent;
    }

    public void shutdown() {
        refresher.cancel();
        client.unregister();
    }

    /** Poruka se šalje u pozadinskoj (virtualnoj) niti, kako RMI poziv ne bi zaustavio sučelje. */
    private void sendMessage(String message) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws RemoteException {
                client.sendMessage(message);
                return null;
            }
        };
        task.setOnFailed(_ -> log.warn("Poruka nije poslana: {}", task.getException().getMessage()));
        Thread.ofVirtual().start(task);
    }

    private void show(RmiClient.Update update) {
        messageField.setDisable(false);
        sendButton.setDisable(false);
        playersList.getItems().setAll(update.players());
        String text = String.join("\n", update.messages());
        if (!text.equals(messagesArea.getText())) {
            messagesArea.setText(text);
            messagesArea.setScrollTop(Double.MAX_VALUE);
        }
    }

    private void showDisconnected() {
        messageField.setDisable(true);
        sendButton.setDisable(true);
        playersList.getItems().clear();
        messagesArea.setText("Chat se spaja…");
    }
}
