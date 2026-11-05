package hr.algebra.kviz.utils;

import hr.algebra.kviz.KvizApplication;
import hr.algebra.kviz.exception.ChatActionException;
import hr.algebra.kviz.jndi.ConfigurationKey;
import hr.algebra.kviz.jndi.ConfigurationReader;
import hr.algebra.kviz.rmi.ChatRemoteService;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.util.Duration;

import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ChatUtils {

    private static final Logger logger = Logger.getLogger(ChatUtils.class.getName());

    private ChatUtils() {
    }

    /**
     * Svake sekunde dohvaća sve poruke s RMI servera i prikazuje ih u TextArea.
     */
    public static Timeline getChatRefreshTimeline(ChatRemoteService chatRemoteService,
                                                  TextArea chatMessageTextArea) {
        Timeline chatMessagesRefreshTimeLine = new Timeline(new KeyFrame(Duration.ZERO, e -> {
            try {
                List<String> chatMessages = chatRemoteService.getAllMessages();

                StringBuilder textMessagesBuilder = new StringBuilder();
                for (String message : chatMessages) {
                    textMessagesBuilder.append(message).append("\n");
                }

                chatMessageTextArea.setText(textMessagesBuilder.toString());
                chatMessageTextArea.setScrollTop(Double.MAX_VALUE);
            } catch (RemoteException ex) {
                throw new ChatActionException("RMI Chat service failed!", ex);
            }
        }), new KeyFrame(Duration.seconds(1)));

        chatMessagesRefreshTimeLine.setCycleCount(Animation.INDEFINITE);
        return chatMessagesRefreshTimeLine;
    }

    public static void sendChatMessage(ChatRemoteService chatRemoteService, TextField chatMessageTextField) {
        String chatMessage = chatMessageTextField.getText();
        if (chatMessage.isBlank()) {
            return;
        }

        try {
            chatRemoteService.sendChatMessage(KvizApplication.loggedInPlayer.getPlayerType() + ": " + chatMessage);
            chatMessageTextField.clear();
        } catch (RemoteException e) {
            throw new ChatActionException("Sending chat message failed!", e);
        }
    }

    public static Optional<ChatRemoteService> initializeChatRemoteService() {
        Optional<ChatRemoteService> chatRemoteServiceOptional = Optional.empty();

        try {
            Registry registry = LocateRegistry.getRegistry(
                    ConfigurationReader.getStringValueForKey(ConfigurationKey.HOSTNAME),
                    ConfigurationReader.getIntegerValueForKey(ConfigurationKey.RMI_PORT));
            chatRemoteServiceOptional = Optional.of(
                    (ChatRemoteService) registry.lookup(ChatRemoteService.REMOTE_OBJECT_NAME));
        } catch (RemoteException | NotBoundException e) {
            logger.log(Level.WARNING, "RMI server nije pokrenut, chat nije dostupan", e);
        }

        return chatRemoteServiceOptional;
    }
}
