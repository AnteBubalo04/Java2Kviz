package hr.algebra.kviz.rmi;

import hr.algebra.kviz.jndi.InitialDirContextCloseable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.naming.Context;
import javax.naming.NamingException;
import java.rmi.RemoteException;
import java.util.Hashtable;
import java.util.List;

/**
 * Klijent RMI servisa (chat i popis igrača). Servise pronalazi preko JNDI-ja (adresa {@code rmi://host:port})
 * i pri spajanju prijavi igrača na popis. Metode se pozivaju iz pozadinskih niti, zato su sinkronizirane.
 */
public class RmiClient {

    /** Ono što klijent dohvati u jednom osvježavanju: sve poruke chata i igrači koji su online. */
    public record Update(List<String> messages, List<String> players) {
    }

    private static final Logger log = LoggerFactory.getLogger(RmiClient.class);
    private static final String INITIAL_CONTEXT_FACTORY = "com.sun.jndi.rmi.registry.RegistryContextFactory";

    private final String providerUrl;
    private final String nickname;
    private ChatService chat;
    private LobbyService lobby;

    public RmiClient(String host, int port, String nickname) {
        this.providerUrl = "rmi://" + host + ":" + port;
        this.nickname = nickname;
    }

    /** Dohvaća poruke i igrače. Ako klijent još nije spojen, prvo se spaja na poslužitelj. */
    public synchronized Update fetch() throws NamingException, RemoteException {
        if (chat == null) {
            connect();
        }
        try {
            return new Update(chat.getMessages(), lobby.getPlayers());
        } catch (RemoteException e) {
            chat = null;
            throw e;
        }
    }

    public synchronized void sendMessage(String message) throws RemoteException {
        if (chat != null) {
            chat.sendMessage(nickname + ": " + message);
        }
    }

    public synchronized boolean isConnected() {
        return chat != null;
    }

    /** Odjava s popisa igrača pri zatvaranju aplikacije. */
    public synchronized void unregister() {
        try {
            if (lobby != null) {
                lobby.unregister(nickname);
            }
        } catch (RemoteException e) {
            log.debug("Odjava s popisa igrača nije uspjela: {}", e.getMessage());
        }
    }

    private void connect() throws NamingException, RemoteException {
        try (InitialDirContextCloseable context = new InitialDirContextCloseable(configureEnvironment())) {
            lobby = (LobbyService) context.lookup(LobbyService.REMOTE_OBJECT_NAME);
            lobby.register(nickname);
            chat = (ChatService) context.lookup(ChatService.REMOTE_OBJECT_NAME);
        }
    }

    private Hashtable<String, String> configureEnvironment() {
        Hashtable<String, String> environment = new Hashtable<>();
        environment.put(Context.INITIAL_CONTEXT_FACTORY, INITIAL_CONTEXT_FACTORY);
        environment.put(Context.PROVIDER_URL, providerUrl);
        return environment;
    }
}
