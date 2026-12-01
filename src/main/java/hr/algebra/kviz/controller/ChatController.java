package hr.algebra.kviz.controller;

import hr.algebra.kviz.chat.ChatClient;
import hr.algebra.kviz.model.PlayerType;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Kontroler chata (Chat.fxml, uključen u glavni ekran). Chat radi prije, za vrijeme i nakon igre,
 * dok god je RMI poslužitelj dostupan. U igri za jednog igrača chat se ne prikazuje.
 */
public class ChatController {

    @FXML
    private VBox chatRoot;
    @FXML
    private TextArea messagesArea;
    @FXML
    private TextField messageField;
    @FXML
    private Button sendButton;

    private final PlayerType playerType;
    private final ChatClient client;

    public ChatController(PlayerType playerType, String host, int rmiPort) {
        this.playerType = playerType;
        this.client = new ChatClient(host, rmiPort, messages -> Platform.runLater(() -> show(messages)));
    }

    @FXML
    private void initialize() {
        chatRoot.setVisible(playerType.isNetworked());
        chatRoot.setManaged(playerType.isNetworked());
        if (playerType.isNetworked()) {
            client.start();
        }
    }

    @FXML
    private void send() {
        String text = messageField.getText().strip();
        if (!text.isEmpty()) {
            client.send(playerType.label() + ": " + text);
            messageField.clear();
        }
    }

    public void shutdown() {
        client.close();
    }

    private void show(List<String> messages) {
        boolean available = client.isConnected();
        messageField.setDisable(!available);
        sendButton.setDisable(!available);
        String text = available ? String.join("\n", messages) : "Chat se spaja…";
        if (!text.equals(messagesArea.getText())) {
            messagesArea.setText(text);
            messagesArea.setScrollTop(Double.MAX_VALUE);
        }
    }
}
