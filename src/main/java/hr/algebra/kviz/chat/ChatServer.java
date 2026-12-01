package hr.algebra.kviz.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.rmi.NoSuchObjectException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

/**
 * RMI poslužitelj chata. Pokreće ga Igrač 1 unutar svoje aplikacije, pa nije potreban zaseban program.
 */
public final class ChatServer {

    private static final Logger log = LoggerFactory.getLogger(ChatServer.class);
    private static final int RANDOM_PORT_HINT = 0;

    // RMI izvezene objekte drži samo slabim referencama: bez ovih (jakih) referenci garbage collector
    // može ukloniti servis i registry, nakon čega chat tiho prestaje raditi.
    private static Registry registry;
    private static ChatService service;

    private ChatServer() {
    }

    public static synchronized void start(int port) {
        try {
            registry = LocateRegistry.createRegistry(port);
            service = new ChatServiceImpl();
            ChatService stub = (ChatService) UnicastRemoteObject.exportObject(service, RANDOM_PORT_HINT);
            registry.rebind(ChatService.REMOTE_OBJECT_NAME, stub);
            log.info("Chat servis registriran u RMI registryju na portu {}", port);
        } catch (RemoteException e) {
            log.error("RMI chat poslužitelj nije pokrenut (je li port {} zauzet?)", port, e);
        }
    }

    public static synchronized void stop() {
        try {
            if (service != null) {
                UnicastRemoteObject.unexportObject(service, true);
            }
            if (registry != null) {
                UnicastRemoteObject.unexportObject(registry, true);
            }
        } catch (NoSuchObjectException e) {
            log.debug("Chat poslužitelj je već zaustavljen", e);
        }
    }
}
