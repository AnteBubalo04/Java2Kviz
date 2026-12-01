package hr.algebra.kviz.network;

import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.GameState;
import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.model.TrueFalseQuestion;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Serializable;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameNetworkTest {

    @Test
    void gameAndAnswersTravelBetweenPlayers() throws Exception {
        int port = freePort();
        BlockingQueue<Serializable> receivedByPlayer2 = new LinkedBlockingQueue<>();
        BlockingQueue<Serializable> receivedByPlayer1 = new LinkedBlockingQueue<>();
        CountDownLatch connected = new CountDownLatch(2);

        try (GameNetwork player1 = new GameNetwork(PlayerType.PLAYER_1, "localhost", port, receivedByPlayer1::add,
                status -> countConnected(status, connected));
             GameNetwork player2 = new GameNetwork(PlayerType.PLAYER_2, "localhost", port, receivedByPlayer2::add,
                     status -> countConnected(status, connected))) {
            // redoslijed pokretanja nije bitan: Igrač 2 pokušava ponovno dok Igrač 1 ne počne čekati
            player2.start();
            player1.start();
            assertTrue(connected.await(15, TimeUnit.SECONDS));

            GameState state = new GameState(List.of(new TrueFalseQuestion("Tvrdnja", "Test", true)), 0, 10, 0, 0);
            player1.send(state);
            assertEquals(state, receivedByPlayer2.poll(5, TimeUnit.SECONDS));

            GameMove move = new GameMove(PlayerType.PLAYER_2, 0, "Tvrdnja", TrueFalseQuestion.TRUE, true, 900);
            player2.send(move);
            assertEquals(move, receivedByPlayer1.poll(5, TimeUnit.SECONDS));
        }
    }

    private static void countConnected(ConnectionStatus status, CountDownLatch connected) {
        if (status == ConnectionStatus.CONNECTED) {
            connected.countDown();
        }
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
