package hr.algebra.kviz.rmi;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.rmi.RemoteException;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Klijent RMI servisa (chat i popis igrača). Servise pronalazi preko JNDI-ja (adresa {@code rmi://host:port}),
 * prijavi igrača na popis i svake sekunde u pozadinskoj niti dohvaća poruke i igrače.
 * Ako poslužitelj još nije pokrenut, pokušava ponovno.
 */
public final class RmiClient implements AutoCloseable {

    /** Što klijent zna nakon osvježavanja; dok poslužitelj nije dostupan, obje liste su prazne. */
    public record Update(List<String> messages, List<String> players) {
    }

    private static final Logger log = LoggerFactory.getLogger(RmiClient.class);
    private static final String RMI_CONTEXT_FACTORY = "com.sun.jndi.rmi.registry.RegistryContextFactory";

    private final String providerUrl;
    private final String nickname;
    private final Consumer<Update> onUpdate;
    private final ScheduledExecutorService executor =
            Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("rmi").factory());
    private volatile ChatService chat;
    private volatile LobbyService lobby;

    /** {@code onUpdate} se poziva u pozadinskoj niti. */
    public RmiClient(String host, int port, String nickname, Consumer<Update> onUpdate) {
        this.providerUrl = "rmi://" + host + ":" + port;
        this.nickname = nickname;
        this.onUpdate = onUpdate;
    }

    public void start() {
        executor.scheduleWithFixedDelay(this::refresh, 0, 1, TimeUnit.SECONDS);
    }

    public void send(String message) {
        executor.execute(() -> {
            try {
                if (chat != null) {
                    chat.sendMessage(nickname + ": " + message);
                    refresh();
                }
            } catch (RemoteException e) {
                log.warn("Poruka nije poslana: {}", e.getMessage());
                chat = null;
            }
        });
    }

    public boolean isConnected() {
        return chat != null && lobby != null;
    }

    private void refresh() {
        try {
            if (!isConnected()) {
                connect();
            }
            onUpdate.accept(new Update(chat.getMessages(), lobby.getPlayers()));
        } catch (NamingException | RemoteException e) {
            log.debug("RMI poslužitelj još nije dostupan: {}", e.getMessage());
            chat = null;
            lobby = null;
            onUpdate.accept(new Update(List.of(), List.of()));
        }
    }

    /** Oba servisa traže se preko JNDI-ja; nakon spajanja igrač se upisuje na popis igrača. */
    private void connect() throws NamingException, RemoteException {
        Hashtable<String, String> environment = new Hashtable<>();
        environment.put(Context.INITIAL_CONTEXT_FACTORY, RMI_CONTEXT_FACTORY);
        environment.put(Context.PROVIDER_URL, providerUrl);
        Context context = new InitialContext(environment);
        try {
            chat = (ChatService) context.lookup(ChatService.REMOTE_OBJECT_NAME);
            lobby = (LobbyService) context.lookup(LobbyService.REMOTE_OBJECT_NAME);
            lobby.register(nickname);
        } finally {
            context.close();
        }
    }

    /** Odjavljuje igrača s popisa i zaustavlja pozadinsku nit. */
    @Override
    public void close() {
        executor.execute(() -> {
            try {
                if (lobby != null) {
                    lobby.unregister(nickname);
                }
            } catch (RemoteException e) {
                log.debug("Odjava s popisa igrača nije uspjela: {}", e.getMessage());
            }
        });
        executor.shutdown();
    }
}
