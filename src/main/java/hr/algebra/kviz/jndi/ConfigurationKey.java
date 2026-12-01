package hr.algebra.kviz.jndi;

/** Ključevi iz konfiguracijske datoteke conf/app.conf. */
public enum ConfigurationKey {
    HOSTNAME("host.name"),
    GAME_SERVER_PORT("game.server.port"),
    RMI_PORT("rmi.server.port");

    private final String key;

    ConfigurationKey(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }
}
