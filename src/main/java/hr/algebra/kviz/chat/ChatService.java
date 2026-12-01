package hr.algebra.kviz.chat;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/** Udaljeno (RMI) sučelje chata: metode se pozivaju na drugom računalu, zato bacaju RemoteException. */
public interface ChatService extends Remote {

    String REMOTE_OBJECT_NAME = "hr.algebra.kviz.chat";

    void sendMessage(String message) throws RemoteException;

    List<String> getMessages() throws RemoteException;
}
