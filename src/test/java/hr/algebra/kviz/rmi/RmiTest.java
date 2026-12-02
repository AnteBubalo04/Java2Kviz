package hr.algebra.kviz.rmi;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RmiTest {

    private static int port;

    @BeforeAll
    static void startServer() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        RmiServer.start(port);
    }

    @AfterAll
    static void stopServer() {
        RmiServer.stop();
    }

    @Test
    void bothPlayersAreOnlineAndChatMessageArrives() throws Exception {
        RmiClient ante = new RmiClient("localhost", port, "Ante");
        RmiClient marko = new RmiClient("localhost", port, "Marko");
        ante.fetch();
        marko.fetch();

        ante.sendMessage("bok!");
        RmiClient.Update update = marko.fetch();

        assertTrue(update.players().containsAll(List.of("Ante", "Marko")));
        assertEquals(List.of("Ante: bok!"), update.messages());
    }

    @Test
    void playerLeavesTheListOnExit() throws Exception {
        RmiClient ivana = new RmiClient("localhost", port, "Ivana");
        ivana.fetch();

        ivana.unregister();

        assertFalse(new RmiClient("localhost", port, "Petra").fetch().players().contains("Ivana"));
    }
}
