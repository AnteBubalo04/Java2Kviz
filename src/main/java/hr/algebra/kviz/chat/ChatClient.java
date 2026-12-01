package hr.algebra.kviz.chat;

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
 * Klijent chata. RMI servis pronalazi preko JNDI-ja (adresa {@code rmi://host:port}) i svake sekunde
 * u pozadinskoj niti dohvaća poruke. Ako poslužitelj još nije pokrenut, pokušava ponovno.
 */
public final class ChatClient implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(ChatClient.class);
    private static final String RMI_CONTEXT_FACTORY = "com.sun.jndi.rmi.registry.RegistryContextFactory";

    private final String providerUrl;
    private final Consumer<List<String>> onMessages;
    private final ScheduledExecutorService executor =
            Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("chat").factory());
    private volatile ChatService service;

    /** {@code onMessages} se poziva u pozadinskoj niti, sa svim porukama, ili s praznom listom dok chat nije dostupan. */
    public ChatClient(String host, int port, Consumer<List<String>> onMessages) {
        this.providerUrl = "rmi://" + host + ":" + port;
        this.onMessages = onMessages;
    }

    public void start() {
        executor.scheduleWithFixedDelay(this::refresh, 0, 1, TimeUnit.SECONDS);
    }

    public void send(String message) {
        executor.execute(() -> {
            try {
                if (service != null) {
                    service.sendMessage(message);
                    refresh();
                }
            } catch (RemoteException e) {
                log.warn("Poruka nije poslana: {}", e.getMessage());
                service = null;
            }
        });
    }

    public boolean isConnected() {
        return service != null;
    }

    private void refresh() {
        try {
            if (service == null) {
                service = lookup();
            }
            onMessages.accept(service.getMessages());
        } catch (NamingException | RemoteException e) {
            log.debug("Chat još nije dostupan: {}", e.getMessage());
            service = null;
            onMessages.accept(List.of());
        }
    }

    private ChatService lookup() throws NamingException {
        Hashtable<String, String> environment = new Hashtable<>();
        environment.put(Context.INITIAL_CONTEXT_FACTORY, RMI_CONTEXT_FACTORY);
        environment.put(Context.PROVIDER_URL, providerUrl);
        Context context = new InitialContext(environment);
        try {
            return (ChatService) context.lookup(ChatService.REMOTE_OBJECT_NAME);
        } finally {
            context.close();
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
