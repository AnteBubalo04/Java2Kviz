package hr.algebra.kviz.network;

import hr.algebra.kviz.model.PlayerType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Closeable;
import java.io.IOException;
import java.io.Serializable;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Mrežna igra za dva igrača: PLAYER_1 čeka spajanje, PLAYER_2 se spaja na njega.
 * Veza se nakon prekida ponovno uspostavlja, pa redoslijed pokretanja igrača nije bitan.
 * Sav mrežni rad odvija se u virtualnim nitima, nikad u JavaFX application threadu.
 */
public final class GameNetwork implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(GameNetwork.class);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration RETRY_DELAY = Duration.ofSeconds(2);

    private final PlayerType playerType;
    private final String host;
    private final int port;
    private final Consumer<Serializable> onMessageReceived;
    private final Consumer<ConnectionStatus> onStatusChanged;
    /** Jedna nit za slanje čuva redoslijed poruka. */
    private final ExecutorService sender = Executors.newSingleThreadExecutor(Thread.ofVirtual().name("slanje").factory());
    private volatile GameConnection connection;
    private volatile ServerSocket serverSocket;
    private volatile boolean closed;

    public GameNetwork(PlayerType playerType, String host, int port,
                       Consumer<Serializable> onMessageReceived, Consumer<ConnectionStatus> onStatusChanged) {
        this.playerType = playerType;
        this.host = host;
        this.port = port;
        this.onMessageReceived = onMessageReceived;
        this.onStatusChanged = onStatusChanged;
    }

    public void start() {
        Thread.ofVirtual().name("mreza-" + playerType).start(this::connectAndListen);
    }

    public void send(Serializable message) {
        GameConnection current = connection;
        if (current == null) {
            log.warn("Protivnik nije spojen, poruka nije poslana");
            return;
        }
        sender.execute(() -> {
            try {
                current.send(message);
            } catch (IOException e) {
                log.warn("Slanje poruke nije uspjelo: {}", e.getMessage());
            }
        });
    }

    private void connectAndListen() {
        onStatusChanged.accept(ConnectionStatus.WAITING);
        while (!closed) {
            boolean connected = false;
            try (GameConnection opened = open()) {
                connection = opened;
                connected = true;
                log.info("[{}] Spojen s igračem {}", playerType, opened.remoteAddress());
                onStatusChanged.accept(ConnectionStatus.CONNECTED);
                while (!closed) {
                    onMessageReceived.accept(opened.receive());
                }
            } catch (IOException e) {
                connection = null;
                if (!closed) {
                    log.info("[{}] Veza nije uspostavljena ili je prekinuta: {}", playerType, e.getMessage());
                    if (connected) {
                        onStatusChanged.accept(ConnectionStatus.DISCONNECTED);
                    }
                    pause();
                }
            }
        }
    }

    private GameConnection open() throws IOException {
        if (playerType == PlayerType.PLAYER_1) {
            if (serverSocket == null) {
                serverSocket = new ServerSocket(port);
            }
            return GameConnection.accept(serverSocket);
        }
        return GameConnection.join(host, port, CONNECT_TIMEOUT);
    }

    private void pause() {
        try {
            Thread.sleep(RETRY_DELAY);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            closed = true;
        }
    }

    @Override
    public void close() {
        closed = true;
        sender.shutdownNow();
        closeQuietly(serverSocket);
        closeQuietly(connection);
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (IOException e) {
            log.debug("Zatvaranje nije uspjelo", e);
        }
    }
}
