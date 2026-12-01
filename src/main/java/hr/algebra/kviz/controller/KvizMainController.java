package hr.algebra.kviz.controller;

import hr.algebra.kviz.model.GameConfiguration;
import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.GamePhase;
import hr.algebra.kviz.model.GameState;
import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.model.QuizGame;
import hr.algebra.kviz.network.ConnectionStatus;
import hr.algebra.kviz.repository.GameConfigurationRepository;
import hr.algebra.kviz.repository.GameMoveRepository;
import hr.algebra.kviz.repository.GameStateRepository;
import hr.algebra.kviz.repository.QuestionRepository;
import hr.algebra.kviz.utils.BackgroundTasks;
import hr.algebra.kviz.utils.DialogUtils;
import javafx.application.HostServices;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Serializable;

public class KvizMainController {

    private static final Logger log = LoggerFactory.getLogger(KvizMainController.class);

    @FXML
    private Label questionNumberLabel;
    @FXML
    private Label timeLabel;
    @FXML
    private Label scoreLabel;
    @FXML
    private Label questionLabel;
    @FXML
    private Label resultLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private VBox answerBox;
    @FXML
    private MenuItem newGameMenuItem;
    @FXML
    private MenuItem loadGameMenuItem;
    @FXML
    private MenuItem saveGameMenuItem;
    @FXML
    private ChatController chatController; // kontroler uključenog Chat.fxml-a (fx:id="chat")

    private final QuizGame game;
    private final QuizTexts texts;
    private final NetworkSession networkSession;
    private final QuizView view;
    private final RoundClock clock;
    private final GameStateRepository gameStateRepository = new GameStateRepository();
    private final GameConfigurationRepository configurationRepository = new GameConfigurationRepository();
    private final QuestionRepository questionRepository = new QuestionRepository();
    private final GameMoveRepository moveRepository;
    private final BackgroundTasks backgroundTasks = new BackgroundTasks();
    private final ToolsMenu toolsMenu;

    public KvizMainController(HostServices hostServices, PlayerType playerType, String host, int gamePort) {
        this.game = new QuizGame(playerType);
        this.texts = new QuizTexts(game, playerType);
        this.moveRepository = new GameMoveRepository(playerType);
        this.networkSession = new NetworkSession(playerType, host, gamePort, this::onMessage, this::resendGame);
        this.view = new QuizView(game, networkSession);
        this.clock = new RoundClock(game, () -> submitAnswer(null));
        this.toolsMenu = new ToolsMenu(hostServices, backgroundTasks, moveRepository, configurationRepository);
    }

    @FXML
    private void initialize() {
        questionNumberLabel.textProperty().bind(view.text(texts::questionNumber));
        timeLabel.textProperty().bind(view.text(texts::time));
        scoreLabel.textProperty().bind(view.text(texts::score));
        resultLabel.textProperty().bind(view.text(texts::result));
        questionLabel.textProperty().bind(view.text(() -> texts.question(networkSession.isConnected())));
        statusLabel.textProperty().bind(view.text(() -> texts.status(networkSession.statusProperty().get())));
        view.bindAnswers(answerBox);
        // Novu igru može pokrenuti bilo koji igrač, ali tek kad su oba spojena.
        newGameMenuItem.disableProperty().bind(networkSession.statusProperty().isNotEqualTo(ConnectionStatus.CONNECTED));
        loadGameMenuItem.disableProperty().bind(newGameMenuItem.disableProperty());
        saveGameMenuItem.disableProperty().bind(game.phaseProperty().isEqualTo(GamePhase.NOT_STARTED));
        game.phaseProperty().subscribe(this::onPhaseChanged);
        networkSession.start();
    }

    @FXML
    private void onAnswer(ActionEvent event) {
        if (event.getSource() instanceof Button button) {
            submitAnswer(button.getText());
        }
    }

    @FXML
    private void newGame() {
        backgroundTasks.run(this::createNewGame, this::startAndShare, "Pokretanje igre");
    }

    @FXML
    private void saveGame() {
        try {
            // stavka izbornika je zaključana dok igra nije pokrenuta, pa snimka stanja uvijek postoji
            gameStateRepository.save(game.snapshot().orElseThrow());
            DialogUtils.showInformation("Spremanje igre", "Igra je spremljena.");
        } catch (IOException e) {
            BackgroundTasks.showError("Spremanje igre", e);
        }
    }

    @FXML
    private void loadGame() {
        try {
            gameStateRepository.load().ifPresentOrElse(this::startAndShare,
                    () -> DialogUtils.showInformation("Učitavanje igre", "Ne postoji spremljena igra."));
        } catch (IOException e) {
            BackgroundTasks.showError("Učitavanje igre", e);
        }
    }

    @FXML
    private void replayGame() {
        toolsMenu.replay();
    }

    @FXML
    private void changeSettings() {
        toolsMenu.changeSettings();
    }

    @FXML
    private void generateDocumentation() {
        toolsMenu.generateDocumentation();
    }

    /** Poziva se pri zatvaranju aplikacije ({@code Application.stop()}). */
    public void shutdown() {
        clock.stop();
        networkSession.close();
        chatController.shutdown();
        backgroundTasks.close();
        moveRepository.close();
    }

    private GameState createNewGame() throws IOException {
        GameConfiguration configuration = configurationRepository.load();
        return new GameState(questionRepository.loadRandomQuestions(configuration.questionsPerGame()), 0,
                configuration.secondsPerQuestion(), 0, 0);
    }

    /** Igra kreće kod ovog igrača, a ista igra (ista pitanja) šalje se protivniku. */
    private void startAndShare(GameState state) {
        startGame(state);
        networkSession.send(state);
    }

    private void startGame(GameState state) {
        if (state.questionIndex() == 0) {
            moveRepository.deleteAllInBackground(); // nova igra: replay kreće ispočetka
        }
        game.start(state);
        clock.restart();
    }

    /** Poruke od protivnika: nova igra (GameState) ili njegov odgovor (GameMove). */
    private void onMessage(Serializable message) {
        switch (message) {
            case GameState state -> startGame(state);
            case GameMove move -> game.opponentAnswered(move);
            default -> log.warn("Nepoznata poruka: {}", message.getClass().getName());
        }
    }

    /** Nakon ponovnog spajanja Igrač 1 šalje igru koja je u tijeku, pa oba igrača nastavljaju isto pitanje. */
    private void resendGame() {
        if (game.isInProgress()) {
            game.snapshot().ifPresent(this::startAndShare);
        }
    }

    /** Odgovor (ili {@code null} kad istekne vrijeme) bilježi se u modelu i šalje protivniku. */
    private void submitAnswer(String answer) {
        game.answer(answer).ifPresent(networkSession::send);
    }

    private void onPhaseChanged(GamePhase phase) {
        if (phase == GamePhase.REVEALED) {
            moveRepository.appendInBackground(game.roundMoves());
        } else if (phase == GamePhase.FINISHED) {
            DialogUtils.showInformation("Kraj igre", texts.finalResult());
        }
    }
}
