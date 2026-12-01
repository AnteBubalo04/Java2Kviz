package hr.algebra.kviz.repository;

import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.PlayerType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.DOMImplementation;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Potezi odigrane igre u XML-u (DOM) za replay. Datoteka se provjerava prema DTD-u (xml/dtd/gameMoves.dtd).
 * Zapisivanje se izvodi u pozadinskoj niti (jedna nit čuva redoslijed zapisa), a {@link ReentrantLock}
 * osigurava da datoteku u jednom trenutku čita ili piše samo jedna nit.
 */
public class GameMoveRepository implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(GameMoveRepository.class);

    private static final String DTD = "dtd/gameMoves.dtd";
    private static final String ROOT = "GameMoves";
    private static final String MOVE = "GameMove";
    private static final List<String> FIELDS = List.of("Player", "QuestionIndex", "Question", "Answer", "Correct", "Points");

    private final Path file;
    private final Lock lock = new ReentrantLock();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(Thread.ofVirtual().name("xml").factory());

    /** Svaki igrač ima svoju datoteku, pa dvije instance na istom računalu ne pišu u istu datoteku. */
    public GameMoveRepository(PlayerType playerType) {
        this(Path.of("xml", "gameMoves-" + playerType.name() + ".xml"));
    }

    public GameMoveRepository(Path file) {
        this.file = file;
    }

    /** Briše poteze prethodne igre u pozadinskoj niti. */
    public void deleteAllInBackground() {
        writer.execute(() -> {
            try {
                deleteAll();
            } catch (IOException e) {
                log.warn("Stari potezi nisu obrisani: {}", e.getMessage());
            }
        });
    }

    /** Dodaje poteze u pozadinskoj niti, kako zapis u datoteku ne bi usporio sučelje. */
    public void appendInBackground(List<GameMove> moves) {
        writer.execute(() -> {
            try {
                append(moves);
            } catch (IOException e) {
                log.warn("Potezi nisu zapisani: {}", e.getMessage());
            }
        });
    }

    @Override
    public void close() {
        writer.shutdown();
    }

    public void deleteAll() throws IOException {
        lock.lock();
        try {
            Files.deleteIfExists(file);
        } finally {
            lock.unlock();
        }
    }

    /** Dodaje poteze na kraj datoteke: učita postojeće, doda nove i ponovno zapiše cijeli dokument. */
    public void append(List<GameMove> newMoves) throws IOException {
        lock.lock();
        try {
            List<GameMove> moves = new ArrayList<>(read());
            moves.addAll(newMoves);
            DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            DOMImplementation dom = builder.getDOMImplementation();
            Document document = dom.createDocument(null, ROOT, dom.createDocumentType(ROOT, null, DTD));
            moves.forEach(move -> document.getDocumentElement().appendChild(toElement(document, move)));
            XmlFiles.write(document, file);
        } catch (ParserConfigurationException e) {
            throw new IOException("Poteze nije moguće zapisati", e);
        } finally {
            lock.unlock();
        }
    }

    public List<GameMove> loadAll() throws IOException {
        lock.lock();
        try {
            return read();
        } finally {
            lock.unlock();
        }
    }

    private List<GameMove> read() throws IOException {
        if (Files.notExists(file)) {
            return List.of();
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // parser provjerava XML prema DTD-u navedenom u DOCTYPE
            factory.setValidating(true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new StrictErrorHandler());
            NodeList nodes = builder.parse(file.toFile()).getElementsByTagName(MOVE);
            List<GameMove> moves = new ArrayList<>();
            for (int i = 0; i < nodes.getLength(); i++) {
                moves.add(fromElement((Element) nodes.item(i)));
            }
            return moves;
        } catch (ParserConfigurationException | SAXException | IllegalArgumentException e) {
            throw new IOException("Datoteka " + file + " nije ispravna: " + e.getMessage(), e);
        }
    }

    private static Element toElement(Document document, GameMove move) {
        List<String> values = List.of(move.player().name(), Integer.toString(move.questionIndex()), move.question(),
                move.answer(), Boolean.toString(move.correct()), Integer.toString(move.points()));
        Element element = document.createElement(MOVE);
        for (int i = 0; i < FIELDS.size(); i++) {
            Element child = document.createElement(FIELDS.get(i));
            child.setTextContent(values.get(i));
            element.appendChild(child);
        }
        return element;
    }

    private static GameMove fromElement(Element element) {
        List<String> values = FIELDS.stream()
                .map(name -> element.getElementsByTagName(name).item(0).getTextContent())
                .toList();
        return new GameMove(PlayerType.valueOf(values.get(0)), Integer.parseInt(values.get(1)), values.get(2),
                values.get(3), Boolean.parseBoolean(values.get(4)), Integer.parseInt(values.get(5)));
    }

    /** Svako upozorenje ili greška pri provjeri prema DTD-u prekida čitanje. */
    private static final class StrictErrorHandler implements ErrorHandler {
        @Override
        public void warning(SAXParseException exception) throws SAXException {
            throw exception;
        }

        @Override
        public void error(SAXParseException exception) throws SAXException {
            throw exception;
        }

        @Override
        public void fatalError(SAXParseException exception) throws SAXException {
            throw exception;
        }
    }
}
