package hr.algebra.kviz.rmi;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.rmi.NoSuchObjectException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

/**
 * RMI poslužitelj s dva servisa: chat i popis igrača (lobby). Pokreće ga Igrač 1 unutar
 * svoje aplikacije, pa nije potreban zaseban program.
 */
public final class RmiServer {

    private static final Logger log = LoggerFactory.getLogger(RmiServer.class);
    private static final int RANDOM_PORT_HINT = 0;

    // RMI izvezene objekte drži samo slabim referencama: bez ovih (jakih) referenci garbage collector
    // može ukloniti servise i registry, nakon čega chat i popis igrača tiho prestaju raditi.
    private static Registry registry;
    private static ChatService chatService;
    private static LobbyService lobbyService;

    private RmiServer() {
    }

    public static synchronized void start(int port) {
        try {
            registry = LocateRegistry.createRegistry(port);
            chatService = new ChatServiceImpl();
            lobbyService = new LobbyServiceImpl();
            registry.rebind(ChatService.REMOTE_OBJECT_NAME, UnicastRemoteObject.exportObject(chatService, RANDOM_PORT_HINT));
            registry.rebind(LobbyService.REMOTE_OBJECT_NAME, UnicastRemoteObject.exportObject(lobbyService, RANDOM_PORT_HINT));
            log.info("Chat i popis igrača registrirani u RMI registryju na portu {}", port);
        } catch (RemoteException e) {
            log.error("RMI poslužitelj nije pokrenut (je li port {} zauzet?)", port, e);
        }
    }

    public static synchronized void stop() {
        unexport(chatService);
        unexport(lobbyService);
        unexport(registry);
    }

    private static void unexport(Remote remote) {
        try {
            if (remote != null) {
                UnicastRemoteObject.unexportObject(remote, true);
            }
        } catch (NoSuchObjectException e) {
            log.debug("Objekt je već uklonjen iz RMI-ja", e);
        }
    }
}
