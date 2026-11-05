package hr.algebra.kviz.jndi;

import javax.naming.Context;
import javax.naming.NamingException;
import java.io.FileReader;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Čita conf/app.conf preko JNDI-ja: datoteku ne otvaramo izravno, nego je tražimo
 * po imenu ("app.conf") u JNDI kontekstu koji pokazuje na mapu conf.
 */
public class ConfigurationReader {

    private static final Logger logger = Logger.getLogger(ConfigurationReader.class.getName());
    private static Properties properties;

    private ConfigurationReader() {
    }

    static {
        properties = new Properties();

        Properties configurationProperties = new Properties();
        configurationProperties.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.fscontext.RefFSContextFactory");
        configurationProperties.put(Context.PROVIDER_URL, "file:./conf/");

        try (InitialDirContextCloseable context = new InitialDirContextCloseable(configurationProperties);
             FileReader fileReader = new FileReader(context.lookup("app.conf").toString())) {
            properties.load(fileReader);
        } catch (NamingException | IOException e) {
            logger.log(Level.SEVERE, "Konfiguraciju nije moguće pročitati!", e);
        }
    }

    public static String getStringValueForKey(ConfigurationKey key) {
        return (String) properties.get(key.getKey());
    }

    public static Integer getIntegerValueForKey(ConfigurationKey key) {
        return Integer.valueOf((String) properties.get(key.getKey()));
    }
}
