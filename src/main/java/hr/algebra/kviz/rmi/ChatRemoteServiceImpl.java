package hr.algebra.kviz.rmi;

import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatRemoteServiceImpl implements ChatRemoteService {

    // RMI poziva metode iz više dretvi istovremeno (oba igrača), zato lista mora biti thread-safe
    private final List<String> chatMessages = new CopyOnWriteArrayList<>();

    @Override
    public void sendChatMessage(String message) throws RemoteException {
        chatMessages.add(message);
    }

    @Override
    public List<String> getAllMessages() throws RemoteException {
        return new ArrayList<>(chatMessages);
    }
}
