package hr.algebra.kviz.network;

import java.io.Closeable;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;

/**
 * Jedna trajna TCP veza između dva igrača. Umjesto nove veze za svaku poruku, veza se otvori
 * jednom i kroz nju se šalju sve poruke: {@code GameState} (nova igra) i {@code GameMove} (odgovor).
 */
public final class GameConnection implements Closeable {

    /**
     * Deserijalizacija podataka s mreže je opasna: napadač može poslati bilo koji serijalizirani objekt.
     * Filtar dopušta samo klase modela igre (i liste iz kojih se sastoje) i ograničava veličinu poruke;
     * sve ostalo ({@code !*}) odbija prije nego što se objekt stvori.
     */
    static final ObjectInputFilter FILTER = ObjectInputFilter.Config.createFilter(
            "maxdepth=10;maxrefs=2000;maxarray=500;maxbytes=500000;"
                    + "hr.algebra.kviz.model.*;java.lang.Enum;"
                    + "java.util.CollSer;java.lang.Object;java.util.ImmutableCollections$List*;!*");

    private final Socket socket;
    private final ObjectOutputStream out;
    private final ObjectInputStream in;

    private GameConnection(Socket socket) throws IOException {
        this.socket = socket;
        // Izlazni stream stvaramo i "flushamo" PRIJE ulaznog: konstruktor ObjectInputStream-a čeka
        // zaglavlje s druge strane, pa bi obrnuti redoslijed na obje strane završio potpunim zastojem.
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.out.flush();
        this.in = new ObjectInputStream(socket.getInputStream());
        this.in.setObjectInputFilter(FILTER);
    }

    public static GameConnection accept(ServerSocket serverSocket) throws IOException {
        return new GameConnection(serverSocket.accept());
    }

    /** Spaja se na igrača koji čeka; ako se veza ne uspostavi u zadanom vremenu, baca iznimku. */
    public static GameConnection join(String host, int port, Duration timeout) throws IOException {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(host, port), Math.toIntExact(timeout.toMillis()));
            return new GameConnection(socket);
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }

    public synchronized void send(Serializable message) throws IOException {
        out.writeObject(message);
        // reset() briše predmemoriju već poslanih objekata; bez njega bi se objekti "pamtili" zauvijek
        out.reset();
        out.flush();
    }

    /** Blokira dok ne stigne sljedeća poruka. */
    public Serializable receive() throws IOException {
        try {
            if (in.readObject() instanceof Serializable message) {
                return message;
            }
            throw new IOException("Primljen je objekt koji se ne može serijalizirati");
        } catch (ClassNotFoundException e) {
            throw new IOException("Primljena je nepoznata klasa", e);
        }
    }

    public String remoteAddress() {
        return socket.getRemoteSocketAddress().toString();
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
