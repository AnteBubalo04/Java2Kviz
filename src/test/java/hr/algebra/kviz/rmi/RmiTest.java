package hr.algebra.kviz.rmi;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
        BlockingQueue<RmiClient.Update> seenByMarko = new LinkedBlockingQueue<>();
        try (RmiClient ante = new RmiClient("localhost", port, "Ante", _ -> { });
             RmiClient marko = new RmiClient("localhost", port, "Marko", seenByMarko::add)) {
            ante.start();
            marko.start();

            RmiClient.Update online = waitFor(seenByMarko, update -> update.players().size() == 2);
            assertEquals(List.of("Ante", "Marko"), online.players());

            ante.send("bok!");
            RmiClient.Update chat = waitFor(seenByMarko, update -> !update.messages().isEmpty());
            assertEquals(List.of("Ante: bok!"), chat.messages());
        }
    }

    private static RmiClient.Update waitFor(BlockingQueue<RmiClient.Update> updates, Predicate<RmiClient.Update> condition)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < deadline) {
            RmiClient.Update update = updates.poll(1, TimeUnit.SECONDS);
            if (update != null && condition.test(update)) {
                return update;
            }
        }
        throw new AssertionError("Očekivano stanje nije stiglo s RMI poslužitelja");
    }
}
