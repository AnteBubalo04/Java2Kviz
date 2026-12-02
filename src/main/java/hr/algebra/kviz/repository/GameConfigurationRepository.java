package hr.algebra.kviz.repository;

import hr.algebra.kviz.model.GameConfiguration;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Konfiguracija igre u XML-u (DOM): svaka postavka je element {@code <Setting key="...">vrijednost</Setting>},
 * pa se postavke čitaju i zapisuju dinamički, po ključu.
 */
public class GameConfigurationRepository {

    public static final Path DEFAULT_FILE = Path.of("xml", "gameConfiguration.xml");

    private static final String ROOT = "GameConfiguration";
    private static final String SETTING = "Setting";
    private static final String KEY = "key";
    private static final String QUESTIONS_PER_GAME = "questionsPerGame";
    private static final String SECONDS_PER_QUESTION = "secondsPerQuestion";

    private final Path file;

    public GameConfigurationRepository() {
        this(DEFAULT_FILE);
    }

    public GameConfigurationRepository(Path file) {
        this.file = file;
    }

    /** Ako datoteka ne postoji, vrijede zadane postavke; postavka koja nedostaje zadržava zadanu vrijednost. */
    public GameConfiguration load() throws IOException {
        if (Files.notExists(file)) {
            return GameConfiguration.DEFAULT;
        }
        try {
            Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile());
            int questions = GameConfiguration.DEFAULT.questionsPerGame();
            int seconds = GameConfiguration.DEFAULT.secondsPerQuestion();
            NodeList settings = document.getElementsByTagName(SETTING);
            for (int i = 0; i < settings.getLength(); i++) {
                Element setting = (Element) settings.item(i);
                int value = Integer.parseInt(setting.getTextContent().strip());
                switch (setting.getAttribute(KEY)) {
                    case QUESTIONS_PER_GAME -> questions = value;
                    case SECONDS_PER_QUESTION -> seconds = value;
                    default -> throw new IOException("Nepoznata postavka: " + setting.getAttribute(KEY));
                }
            }
            return new GameConfiguration(questions, seconds);
        } catch (ParserConfigurationException | SAXException | IllegalArgumentException e) {
            throw new IOException("Konfiguracija " + file + " nije ispravna: " + e.getMessage(), e);
        }
    }

    public void save(GameConfiguration configuration) throws IOException {
        try {
            Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element root = document.createElement(ROOT);
            document.appendChild(root);
            root.appendChild(setting(document, QUESTIONS_PER_GAME, configuration.questionsPerGame()));
            root.appendChild(setting(document, SECONDS_PER_QUESTION, configuration.secondsPerQuestion()));
            Files.createDirectories(file.toAbsolutePath().getParent());
            Transformer transformer = TransformerFactory.newDefaultInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.transform(new DOMSource(document), new StreamResult(file.toFile()));
        } catch (ParserConfigurationException | TransformerException e) {
            throw new IOException("Konfiguraciju nije moguće zapisati", e);
        }
    }

    private static Element setting(Document document, String key, int value) {
        Element setting = document.createElement(SETTING);
        setting.setAttribute(KEY, key);
        setting.setTextContent(Integer.toString(value));
        return setting;
    }
}
