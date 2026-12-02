package hr.algebra.kviz.jndi;

import javax.naming.Context;
import javax.naming.NamingException;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Hashtable;
import java.util.Properties;

/**
 * Čita conf/app.conf preko JNDI-ja: datoteku ne otvaramo izravno, nego je po imenu ("app.conf")
 * tražimo u JNDI kontekstu koji pokazuje na mapu conf.
 */
public final class ConfigurationReader {

    private static final String INITIAL_CONTEXT_FACTORY = "com.sun.jndi.fscontext.RefFSContextFactory";
    private static final String PROVIDER_URL = "file:" + Path.of("conf").toAbsolutePath();
    private static final String CONFIGURATION_FILE = "app.conf";

    private final Properties properties;

    private ConfigurationReader(Properties properties) {
        this.properties = properties;
    }

    /** Baca iznimku s jasnom porukom ako datoteka ne postoji ili je nije moguće pročitati. */
    public static ConfigurationReader load() throws NamingException, IOException {
        try (InitialDirContextCloseable context = new InitialDirContextCloseable(configureEnvironment());
             Reader reader = Files.newBufferedReader(Path.of(context.lookup(CONFIGURATION_FILE).toString()))) {
            Properties properties = new Properties();
            properties.load(reader);
            return new ConfigurationReader(properties);
        }
    }

    private static Hashtable<String, String> configureEnvironment() {
        Hashtable<String, String> environment = new Hashtable<>();
        environment.put(Context.INITIAL_CONTEXT_FACTORY, INITIAL_CONTEXT_FACTORY);
        environment.put(Context.PROVIDER_URL, PROVIDER_URL);
        return environment;
    }

    public String getString(ConfigurationKey key) {
        String value = properties.getProperty(key.getKey());
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("U conf/app.conf nedostaje ključ " + key.getKey());
        }
        return value.strip();
    }

    public int getInt(ConfigurationKey key) {
        try {
            return Integer.parseInt(getString(key));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Ključ " + key.getKey() + " u conf/app.conf mora biti broj", e);
        }
    }
}
