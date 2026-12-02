package hr.algebra.kviz.rmi;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

public class LobbyServiceImpl implements LobbyService {

    // igrači se prijavljuju iz više niti istovremeno, zato skup mora biti thread-safe (i sortiran za prikaz)
    private final Set<String> players = new ConcurrentSkipListSet<>();

    @Override
    public void register(String nickname) {
        players.add(nickname);
    }

    @Override
    public void unregister(String nickname) {
        players.remove(nickname);
    }

    @Override
    public List<String> getPlayers() {
        return List.copyOf(players);
    }
}
