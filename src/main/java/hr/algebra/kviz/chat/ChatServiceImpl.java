package hr.algebra.kviz.chat;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatServiceImpl implements ChatService {

    // RMI poziva metode iz više niti istovremeno (oba igrača), zato lista mora biti thread-safe
    private final List<String> messages = new CopyOnWriteArrayList<>();

    @Override
    public void sendMessage(String message) {
        messages.add(message);
    }

    @Override
    public List<String> getMessages() {
        return List.copyOf(messages);
    }
}
