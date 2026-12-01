package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.network.ConnectionStatus;
import hr.algebra.kviz.network.GameNetwork;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

import java.io.Serializable;
import java.util.function.Consumer;

/**
 * Povezuje igru s mrežom: poruke šalje protivniku, a primljene predaje kontroleru u JavaFX niti.
 * Za igru na jednom računalu mreža se ne koristi, pa su sve metode tada bez učinka.
 */
final class NetworkSession {

    private final PlayerType playerType;
    private final ReadOnlyObjectWrapper<ConnectionStatus> status;
    private final GameNetwork network;
    private final Runnable onConnected;

    NetworkSession(PlayerType playerType, String host, int port,
                   Consumer<Serializable> onMessage, Runnable onConnected) {
        this.playerType = playerType;
        this.onConnected = onConnected;
        this.status = new ReadOnlyObjectWrapper<>(
                playerType.isNetworked() ? ConnectionStatus.WAITING : ConnectionStatus.CONNECTED);
        // Povratne funkcije pozivaju se u mrežnoj niti, a model i sučelje mijenjamo samo u JavaFX niti.
        this.network = playerType.isNetworked()
                ? new GameNetwork(playerType, host, port,
                        message -> Platform.runLater(() -> onMessage.accept(message)),
                        newStatus -> Platform.runLater(() -> onStatusChanged(newStatus)))
                : null;
    }

    void start() {
        if (network != null) {
            network.start();
        }
    }

    void send(Serializable message) {
        if (network != null) {
            network.send(message);
        }
    }

    boolean isConnected() {
        return status.get() == ConnectionStatus.CONNECTED;
    }

    ReadOnlyObjectProperty<ConnectionStatus> statusProperty() {
        return status.getReadOnlyProperty();
    }

    void close() {
        if (network != null) {
            network.close();
        }
    }

    private void onStatusChanged(ConnectionStatus newStatus) {
        status.set(newStatus);
        // Kad se igrači ponovno spoje, Igrač 1 šalje trenutno stanje kako bi oba igrača imala istu igru.
        if (newStatus == ConnectionStatus.CONNECTED && playerType == PlayerType.PLAYER_1) {
            onConnected.run();
        }
    }
}
