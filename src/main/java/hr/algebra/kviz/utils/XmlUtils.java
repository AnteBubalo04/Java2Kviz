package hr.algebra.kviz.utils;

import hr.algebra.kviz.exception.XmlParseException;
import hr.algebra.kviz.model.GameConfiguration;
import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.GameMoveTag;
import hr.algebra.kviz.model.PlayerType;
import org.w3c.dom.DOMImplementation;
import org.w3c.dom.Document;
import org.w3c.dom.DocumentType;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.Text;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * DOM rad s XML-om: potezi za replay (xml/gameMoves.xml) i konfiguracija igre (xml/gameConfiguration.xml).
 */
public class XmlUtils {

    private static final Logger logger = Logger.getLogger(XmlUtils.class.getName());

    private XmlUtils() {
    }

    private static final String DOCTYPE = "DOCTYPE";
    private static final String DTD = "dtd/gameMoves.dtd";
    private static final String GAME_MOVES = "GameMoves";
    private static final String FILENAME = "xml/gameMoves.xml";

    private static final String CONFIGURATION_FILENAME = "xml/gameConfiguration.xml";
    private static final String GAME_CONFIGURATION = "GameConfiguration";
    private static final String SETTING = "Setting";
    private static final String KEY = "key";
    private static final String QUESTIONS_PER_GAME = "questionsPerGame";
    private static final String SECONDS_PER_QUESTION = "secondsPerQuestion";

    // ------------------------------------------------------------ potezi (replay)

    /**
     * Učitava sve dosadašnje poteze, dodaje novi i ponovno zapisuje cijelu datoteku.
     */
    public static void saveNewMove(GameMove gameMove) {
        try {
            List<GameMove> gameMoveList = loadGameMoves();
            gameMoveList.add(gameMove);

            Document document = createDocument(GAME_MOVES);
            for (GameMove nextGameMove : gameMoveList) {
                appendGameMoveElement(nextGameMove, document);
            }

            saveDocument(document, FILENAME);
        } catch (ParserConfigurationException | TransformerException e) {
            throw new XmlParseException("An error occured while saving XML move", e);
        }
    }

    public static List<GameMove> loadGameMoves() {
        if (!Files.exists(Path.of(FILENAME))) {
            return new ArrayList<>();
        }

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        // parser provjerava XML prema DTD-u (xml/dtd/gameMoves.dtd)
        factory.setValidating(true);
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new ErrorHandler() {
                @Override
                public void warning(SAXParseException exception) {
                    throw new XmlParseException("A warning occured while building XML with game moves!", exception);
                }

                @Override
                public void error(SAXParseException exception) {
                    throw new XmlParseException("An error occured while building XML with game moves!", exception);
                }

                @Override
                public void fatalError(SAXParseException exception) {
                    throw new XmlParseException("A fatal error occured while building XML with game moves!", exception);
                }
            });
            Document document = builder.parse(new File(FILENAME));
            return retrieveGameMoves(document);
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new XmlParseException("An error occured while parsing games moves in XML format!", e);
        }
    }

    public static void deleteGameMoves() {
        new File(FILENAME).delete();
    }

    private static List<GameMove> retrieveGameMoves(Document document) {
        List<GameMove> gameMoves = new ArrayList<>();
        NodeList nodes = document.getDocumentElement().getElementsByTagName(GameMoveTag.GAME_MOVE.getTagName());

        for (int i = 0; i < nodes.getLength(); i++) {
            Element item = (Element) nodes.item(i);
            GameMove gameMove = new GameMove();
            gameMove.setPlayerType(PlayerType.valueOf(getText(item, GameMoveTag.PLAYER)));
            gameMove.setQuestionIndex(Integer.parseInt(getText(item, GameMoveTag.QUESTION_INDEX)));
            gameMove.setQuestion(getText(item, GameMoveTag.QUESTION));
            gameMove.setAnswer(getText(item, GameMoveTag.ANSWER));
            gameMove.setCorrect(Boolean.parseBoolean(getText(item, GameMoveTag.CORRECT)));
            gameMove.setPoints(Integer.parseInt(getText(item, GameMoveTag.POINTS)));
            gameMoves.add(gameMove);
        }

        return gameMoves;
    }

    private static String getText(Element element, GameMoveTag tag) {
        return element.getElementsByTagName(tag.getTagName()).item(0).getTextContent();
    }

    private static Document createDocument(String element) throws ParserConfigurationException {
        DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
        DOMImplementation dom = builder.getDOMImplementation();
        DocumentType docType = dom.createDocumentType(DOCTYPE, null, DTD);
        return dom.createDocument(null, element, docType);
    }

    private static void appendGameMoveElement(GameMove gameMove, Document document) {
        Element element = document.createElement(GameMoveTag.GAME_MOVE.getTagName());
        document.getDocumentElement().appendChild(element);

        element.appendChild(createElement(document, GameMoveTag.PLAYER.getTagName(), gameMove.getPlayerType().name()));
        element.appendChild(createElement(document, GameMoveTag.QUESTION_INDEX.getTagName(),
                gameMove.getQuestionIndex().toString()));
        element.appendChild(createElement(document, GameMoveTag.QUESTION.getTagName(), gameMove.getQuestion()));
        element.appendChild(createElement(document, GameMoveTag.ANSWER.getTagName(), gameMove.getAnswer()));
        element.appendChild(createElement(document, GameMoveTag.CORRECT.getTagName(), gameMove.getCorrect().toString()));
        element.appendChild(createElement(document, GameMoveTag.POINTS.getTagName(), gameMove.getPoints().toString()));
    }

    // ------------------------------------------------------------ konfiguracija

    /**
     * Čita sve Setting elemente redom i prepoznaje ih po atributu key.
     * Nepoznate postavke se preskaču, a one koje nedostaju ostaju na zadanim vrijednostima.
     */
    public static GameConfiguration loadGameConfiguration() {
        GameConfiguration gameConfiguration = new GameConfiguration();

        if (!Files.exists(Path.of(CONFIGURATION_FILENAME))) {
            return gameConfiguration;
        }

        try {
            DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            Document document = builder.parse(new File(CONFIGURATION_FILENAME));
            NodeList settings = document.getElementsByTagName(SETTING);

            for (int i = 0; i < settings.getLength(); i++) {
                Element setting = (Element) settings.item(i);
                String value = setting.getTextContent().trim();

                switch (setting.getAttribute(KEY)) {
                    case QUESTIONS_PER_GAME -> gameConfiguration.setQuestionsPerGame(Integer.parseInt(value));
                    case SECONDS_PER_QUESTION -> gameConfiguration.setSecondsPerQuestion(Integer.parseInt(value));
                    default -> logger.warning("Nepoznata postavka: " + setting.getAttribute(KEY));
                }
            }
        } catch (ParserConfigurationException | SAXException | IOException | NumberFormatException e) {
            throw new XmlParseException("An error occured while reading the game configuration!", e);
        }

        return gameConfiguration;
    }

    public static void saveGameConfiguration(GameConfiguration gameConfiguration) {
        try {
            Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
            Element root = document.createElement(GAME_CONFIGURATION);
            document.appendChild(root);

            root.appendChild(createSetting(document, QUESTIONS_PER_GAME, gameConfiguration.getQuestionsPerGame()));
            root.appendChild(createSetting(document, SECONDS_PER_QUESTION, gameConfiguration.getSecondsPerQuestion()));

            saveDocument(document, CONFIGURATION_FILENAME);
        } catch (ParserConfigurationException | TransformerException e) {
            throw new XmlParseException("An error occured while saving the game configuration!", e);
        }
    }

    private static Element createSetting(Document document, String key, Integer value) {
        Element setting = document.createElement(SETTING);
        setting.setAttribute(KEY, key);
        setting.setTextContent(value.toString());
        return setting;
    }

    // ------------------------------------------------------------ zajedničko

    private static void saveDocument(Document document, String filename) throws TransformerException {
        Transformer transformer = TransformerFactory.newDefaultInstance().newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        if (document.getDoctype() != null) {
            transformer.setOutputProperty(OutputKeys.DOCTYPE_SYSTEM, document.getDoctype().getSystemId());
        }
        transformer.transform(new DOMSource(document), new StreamResult(new File(filename)));
    }

    private static Node createElement(Document document, String tagName, String data) {
        Element element = document.createElement(tagName);
        Text text = document.createTextNode(data);
        element.appendChild(text);
        return element;
    }
}
