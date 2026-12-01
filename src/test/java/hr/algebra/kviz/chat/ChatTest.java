package hr.algebra.kviz.chat;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChatTest {

    @Test
    void messageFromOnePlayerReachesTheOther() throws Exception {
        int port = freePort();
        BlockingQueue<List<String>> seenByPlayer2 = new LinkedBlockingQueue<>();
        ChatServer.start(port);
        try (ChatClient player1 = new ChatClient("localhost", port, _ -> { });
             ChatClient player2 = new ChatClient("localhost", port, seenByPlayer2::add)) {
            player1.start();
            player2.start();
            waitUntilConnected(player1);

            player1.send("Igrač 1: bok!");

            List<String> messages = List.of();
            long deadline = System.currentTimeMillis() + 5000;
            while (messages.isEmpty() && System.currentTimeMillis() < deadline) {
                messages = seenByPlayer2.poll(2, TimeUnit.SECONDS);
                messages = messages == null ? List.of() : messages;
            }
            assertEquals(List.of("Igrač 1: bok!"), messages);
        } finally {
            ChatServer.stop();
        }
    }

    private static void waitUntilConnected(ChatClient client) throws InterruptedException {
        for (int i = 0; i < 50 && !client.isConnected(); i++) {
            Thread.sleep(100);
        }
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
