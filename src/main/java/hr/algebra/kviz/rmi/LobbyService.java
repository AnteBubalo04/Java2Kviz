package hr.algebra.kviz.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/** Udaljeni popis igrača koji su online; iz njega igrač bira suigrača za novu igru. */
public interface LobbyService extends Remote {

    String REMOTE_OBJECT_NAME = "hr.algebra.kviz.lobby";

    void register(String nickname) throws RemoteException;

    void unregister(String nickname) throws RemoteException;

    List<String> getPlayers() throws RemoteException;
}
