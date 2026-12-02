package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.rmi.RmiClient;
import hr.algebra.kviz.utils.DialogUtils;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Optional;

/**
 * Kontroler donjeg dijela ekrana (Lobby.fxml): chat i popis igrača koji su online, oboje preko RMI-ja.
 * Radi prije, za vrijeme i nakon igre. U igri za jednog igrača se ne prikazuje.
 */
public class LobbyController {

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

    public LobbyController(PlayerType playerType, String nickname, String host, int rmiPort) {
        this.playerType = playerType;
        this.nickname = nickname;
        this.client = new RmiClient(host, rmiPort, nickname, update -> Platform.runLater(() -> show(update)));
    }

    @FXML
    private void initialize() {
        lobbyRoot.setVisible(playerType.isNetworked());
        lobbyRoot.setManaged(playerType.isNetworked());
        if (playerType.isNetworked()) {
            client.start();
        }
    }

    @FXML
    private void send() {
        String text = messageField.getText().strip();
        if (!text.isEmpty()) {
            client.send(text);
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
        opponent.ifPresent(name -> client.send("pokrenuo je igru sa suigračem " + name));
        return opponent;
    }

    public void shutdown() {
        client.close();
    }

    private void show(RmiClient.Update update) {
        boolean available = client.isConnected();
        messageField.setDisable(!available);
        sendButton.setDisable(!available);
        playersList.getItems().setAll(update.players());
        String text = available ? String.join("\n", update.messages()) : "Chat se spaja…";
        if (!text.equals(messagesArea.getText())) {
            messagesArea.setText(text);
            messagesArea.setScrollTop(Double.MAX_VALUE);
        }
    }
}
