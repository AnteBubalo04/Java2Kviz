package hr.algebra.kviz.rmi;

import hr.algebra.kviz.jndi.ConfigurationKey;
import hr.algebra.kviz.jndi.ConfigurationReader;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Zaseban program koji pokreće RMI registry i u njega registrira chat servis.
 * Pokreće se prije igrača (run konfiguracija "RMI server").
 */
public class RmiServer {

    private static final int RANDOM_PORT_HINT = 0;
    private static final Logger logger = Logger.getLogger(RmiServer.class.getName());

    public static void main(String[] args) {
        try {
            Registry registry = LocateRegistry.createRegistry(
                    ConfigurationReader.getIntegerValueForKey(ConfigurationKey.RMI_PORT));
            ChatRemoteService chatRemoteService = new ChatRemoteServiceImpl();
            ChatRemoteService skeleton = (ChatRemoteService) UnicastRemoteObject.exportObject(chatRemoteService,
                    RANDOM_PORT_HINT);
            registry.rebind(ChatRemoteService.REMOTE_OBJECT_NAME, skeleton);
            logger.info("Chat servis registriran u RMI registryju");
        } catch (RemoteException e) {
            logger.log(Level.SEVERE, "RMI server nije moguće pokrenuti!", e);
        }
    }
}
