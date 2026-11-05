package hr.algebra.kviz.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface ChatRemoteService extends Remote {
    String REMOTE_OBJECT_NAME = "hr.algebra.kviz.rmi.chat";

    void sendChatMessage(String message) throws RemoteException;

    List<String> getAllMessages() throws RemoteException;
}
