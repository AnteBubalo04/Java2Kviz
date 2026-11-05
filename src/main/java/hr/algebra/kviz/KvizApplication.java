package hr.algebra.kviz;

import hr.algebra.kviz.controller.KvizMainController;
import hr.algebra.kviz.jndi.ConfigurationKey;
import hr.algebra.kviz.jndi.ConfigurationReader;
import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.GameState;
import hr.algebra.kviz.model.LoggedInPlayerGameContext;
import hr.algebra.kviz.model.PlayerType;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;

public class KvizApplication extends Application {

    public static final LoggedInPlayerGameContext loggedInPlayer = new LoggedInPlayerGameContext();
    private static final Logger logger = Logger.getLogger(KvizApplication.class.getName());

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(KvizApplication.class.getResource("MainScreen.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 700, 750);
        stage.setTitle("Java2 Kviz - " + loggedInPlayer.getPlayerType());
        stage.setScene(scene);
        stage.show();

        if (loggedInPlayer.isMultiplayer()) {
            Integer port = PlayerType.PLAYER_1.equals(loggedInPlayer.getPlayerType())
                    ? ConfigurationReader.getIntegerValueForKey(ConfigurationKey.PLAYER_1_SERVER_PORT)
                    : ConfigurationReader.getIntegerValueForKey(ConfigurationKey.PLAYER_2_SERVER_PORT);

            Thread serverThread = new Thread(() -> acceptRequests(port));
            // daemon dretva ne drži aplikaciju živom nakon zatvaranja prozora
            serverThread.setDaemon(true);
            serverThread.start();
        }
    }

    /**
     * Tip igrača zadaje se kao argument: SINGLE_PLAYER, PLAYER_1 ili PLAYER_2.
     */
    public static void main(String[] args) {
        String playerTypeArgument = args.length > 0 ? args[0] : PlayerType.SINGLE_PLAYER.name();

        boolean playerTypeExists = false;
        for (PlayerType playerType : PlayerType.values()) {
            if (playerType.name().equals(playerTypeArgument)) {
                playerTypeExists = true;
                break;
            }
        }

        if (!playerTypeExists) {
            logger.log(Level.SEVERE, "Nepostojeći tip igrača: {0}", playerTypeArgument);
            System.exit(0);
        }

        loggedInPlayer.setPlayerType(PlayerType.valueOf(playerTypeArgument));
        launch();
    }

    // ------------------------------------------------------------ server: primanje poruka od protivnika

    private static void acceptRequests(Integer port) {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            logger.log(Level.INFO, "Server listening on port: {0}", serverSocket.getLocalPort());

            while (true) {
                Socket clientSocket = serverSocket.accept();
                logger.log(Level.INFO, "Client connected from port {0}", clientSocket.getPort());
                new Thread(() -> processSerializableClient(clientSocket)).start();
            }
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Server socket error", e);
        }
    }

    /**
     * Protivnik šalje GameState (nova igra) ili GameMove (odgovor na pitanje).
     */
    private static void processSerializableClient(final Socket clientSocket) {
        try (clientSocket;
             ObjectInputStream ois = new ObjectInputStream(clientSocket.getInputStream());
             ObjectOutputStream oos = new ObjectOutputStream(clientSocket.getOutputStream())) {

            Object receivedObject = ois.readObject();

            if (receivedObject instanceof GameState gameState) {
                logger.info("New game received from Player 1");
                KvizMainController.startGameFromOpponent(gameState);
            } else if (receivedObject instanceof GameMove gameMove) {
                logger.log(Level.INFO, "Game move received: {0}", gameMove);
                KvizMainController.opponentAnswered(gameMove);
            }

            oos.writeObject("Success");
        } catch (IOException | ClassNotFoundException e) {
            logger.log(Level.SEVERE, "Error while receiving data from the opponent", e);
        }
    }

    // ------------------------------------------------------------ klijent: slanje poruka protivniku

    /**
     * Šalje objekt drugom igraču: Igrač 1 šalje na port Igrača 2 i obrnuto.
     */
    public static void sendRequest(final Serializable data) {
        Integer opponentPort = PlayerType.PLAYER_1.equals(loggedInPlayer.getPlayerType())
                ? ConfigurationReader.getIntegerValueForKey(ConfigurationKey.PLAYER_2_SERVER_PORT)
                : ConfigurationReader.getIntegerValueForKey(ConfigurationKey.PLAYER_1_SERVER_PORT);

        try (Socket clientSocket = new Socket(
                ConfigurationReader.getStringValueForKey(ConfigurationKey.HOSTNAME), opponentPort)) {
            logger.info("Client is connecting to " + clientSocket.getInetAddress() + ":" + clientSocket.getPort());
            sendSerializableRequest(clientSocket, data);
        } catch (IOException | ClassNotFoundException e) {
            logger.log(Level.WARNING, "Protivnik nije dostupan", e);
        }
    }

    private static void sendSerializableRequest(Socket client, Serializable data)
            throws IOException, ClassNotFoundException {
        ObjectOutputStream oos = new ObjectOutputStream(client.getOutputStream());
        ObjectInputStream ois = new ObjectInputStream(client.getInputStream());
        oos.writeObject(data);
        logger.log(Level.INFO, "Object value read: {0}", ois.readObject());
    }
}
