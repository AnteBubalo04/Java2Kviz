package hr.algebra.kviz.controller;

import hr.algebra.kviz.KvizApplication;
import hr.algebra.kviz.exception.GameDataException;
import hr.algebra.kviz.exception.XmlParseException;
import hr.algebra.kviz.model.GameConfiguration;
import hr.algebra.kviz.model.GameMove;
import hr.algebra.kviz.model.GameState;
import hr.algebra.kviz.model.LoggedInPlayerGameContext;
import hr.algebra.kviz.model.PlayerType;
import hr.algebra.kviz.model.Question;
import hr.algebra.kviz.rmi.ChatRemoteService;
import hr.algebra.kviz.utils.ChatUtils;
import hr.algebra.kviz.utils.DialogUtils;
import hr.algebra.kviz.utils.DocumentationUtils;
import hr.algebra.kviz.utils.FileUtils;
import hr.algebra.kviz.utils.GameUtils;
import hr.algebra.kviz.utils.QuestionUtils;
import hr.algebra.kviz.utils.XmlUtils;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.util.Duration;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class KvizMainController {

    private static final Logger logger = Logger.getLogger(KvizMainController.class.getName());

    // mrežna dretva ne može pozvati metodu objekta koji ne zna, zato pamtimo jedini kontroler
    private static KvizMainController instance;

    @FXML
    private MenuItem newGameMenuItem;

    @FXML
    private MenuItem saveGameMenuItem;

    @FXML
    private MenuItem loadGameMenuItem;

    @FXML
    private Label questionNumberLabel;

    @FXML
    private Label timeLabel;

    @FXML
    private Label scoreLabel;

    @FXML
    private Label questionLabel;

    @FXML
    private Button answerButton1;

    @FXML
    private Button answerButton2;

    @FXML
    private Button answerButton3;

    @FXML
    private Button answerButton4;

    @FXML
    private Label resultLabel;

    @FXML
    private Label theLastGameMoveLabel;

    @FXML
    private TextField chatMessageTextField;

    @FXML
    private TextArea chatMessageTextArea;

    @FXML
    private Button chatMessageButton;

    private final LoggedInPlayerGameContext context = KvizApplication.loggedInPlayer;
    private Button[] answerButtons;
    private Timeline countdownTimeline;
    private ChatRemoteService chatRemoteService;
    private boolean gameInProgress = false;

    public void initialize() {
        instance = this;
        answerButtons = new Button[]{answerButton1, answerButton2, answerButton3, answerButton4};
        disableAnswerButtons(true);

        if (context.isMultiplayer()) {
            // spremanje i učitavanje igre postoje samo u igri za jednog igrača
            saveGameMenuItem.setDisable(true);
            loadGameMenuItem.setDisable(true);

            Optional<ChatRemoteService> chatRemoteServiceOptional = ChatUtils.initializeChatRemoteService();
            if (chatRemoteServiceOptional.isPresent()) {
                chatRemoteService = chatRemoteServiceOptional.get();
                Timeline chatMessagesRefreshTimeLine =
                        ChatUtils.getChatRefreshTimeline(chatRemoteService, chatMessageTextArea);
                chatMessagesRefreshTimeLine.play();
            } else {
                chatMessageTextArea.setText("Chat nije dostupan - pokreni RmiServer.");
                chatMessageButton.setDisable(true);
            }
        } else {
            chatMessageTextField.setVisible(false);
            chatMessageTextArea.setVisible(false);
            chatMessageButton.setVisible(false);
        }

        if (PlayerType.PLAYER_2.equals(context.getPlayerType())) {
            // novu igru pokreće Igrač 1 i šalje pitanja Igraču 2
            newGameMenuItem.setDisable(true);
            questionLabel.setText("Čekam da Igrač 1 pokrene igru...");
        } else {
            questionLabel.setText("Pokreni igru: Igra -> Nova igra");
        }

        Timeline showTheLastGameMoveTimeline = FileUtils.getTheLastGameMoveRefreshTimeline(theLastGameMoveLabel);
        showTheLastGameMoveTimeline.play();
    }

    // ------------------------------------------------------------ izbornik

    public void startNewGame() {
        GameConfiguration gameConfiguration = XmlUtils.loadGameConfiguration();
        questionLabel.setText("Učitavam pitanja...");

        // pitanja se učitavaju u zasebnoj dretvi kako sučelje ne bi zastalo
        new Thread(() -> {
            List<Question> questions = QuestionUtils.loadRandomQuestions(gameConfiguration.getQuestionsPerGame());
            GameState gameState = new GameState(questions, 0, gameConfiguration.getSecondsPerQuestion(), 0);

            if (PlayerType.PLAYER_1.equals(context.getPlayerType())) {
                KvizApplication.sendRequest(gameState);
            }

            Platform.runLater(() -> startGame(gameState));
        }).start();
    }

    public void saveGame() {
        if (!gameInProgress) {
            DialogUtils.showDialog("Spremanje igre", "Nema igre koju je moguće spremiti.", Alert.AlertType.WARNING);
            return;
        }

        try {
            GameUtils.saveGame(GameUtils.generateGameState());
            DialogUtils.showDialog("Spremanje igre", "Igra je spremljena.", Alert.AlertType.INFORMATION);
        } catch (GameDataException e) {
            logger.log(Level.SEVERE, e.getMessage(), e);
            DialogUtils.showDialog("Pogreška!", "Igru nije moguće spremiti.", Alert.AlertType.ERROR);
        }
    }

    public void loadGame() {
        try {
            GameState gameState = GameUtils.loadGame();
            stopCountdown();
            GameUtils.loadGameState(gameState);
            gameInProgress = true;

            if (context.getQuestionIndex() < context.getQuestions().size()) {
                showQuestion();
            } else {
                gameOver();
            }
        } catch (GameDataException e) {
            logger.log(Level.SEVERE, e.getMessage(), e);
            DialogUtils.showDialog("Pogreška!", "Nema spremljene igre.", Alert.AlertType.ERROR);
        }
    }

    public void replayGame() {
        if (gameInProgress) {
            DialogUtils.showDialog("Replay", "Replay je moguć tek kad igra završi.", Alert.AlertType.WARNING);
            return;
        }

        try {
            List<GameMove> gameMoves = XmlUtils.loadGameMoves();
            if (gameMoves.isEmpty()) {
                DialogUtils.showDialog("Replay", "Nema spremljenih poteza.", Alert.AlertType.INFORMATION);
                return;
            }
            GameUtils.startReplayGame(gameMoves, questionLabel, resultLabel);
        } catch (XmlParseException e) {
            logger.log(Level.SEVERE, e.getMessage(), e);
            DialogUtils.showDialog("Pogreška!", "XML s potezima nije ispravan.", Alert.AlertType.ERROR);
        }
    }

    public void changeSettings() {
        GameConfiguration gameConfiguration = XmlUtils.loadGameConfiguration();

        Optional<String> questionsPerGame = askForNumber("Broj pitanja po igri:", gameConfiguration.getQuestionsPerGame());
        Optional<String> secondsPerQuestion = askForNumber("Sekundi po pitanju:", gameConfiguration.getSecondsPerQuestion());

        try {
            questionsPerGame.ifPresent(value -> gameConfiguration.setQuestionsPerGame(Integer.parseInt(value)));
            secondsPerQuestion.ifPresent(value -> gameConfiguration.setSecondsPerQuestion(Integer.parseInt(value)));
            XmlUtils.saveGameConfiguration(gameConfiguration);
        } catch (NumberFormatException e) {
            DialogUtils.showDialog("Pogreška!", "Upiši cijeli broj.", Alert.AlertType.ERROR);
        }
    }

    private Optional<String> askForNumber(String text, Integer currentValue) {
        TextInputDialog dialog = new TextInputDialog(currentValue.toString());
        dialog.setTitle("Postavke");
        dialog.setHeaderText(null);
        dialog.setContentText(text);
        return dialog.showAndWait();
    }

    public void generateDocumentation() {
        try {
            DocumentationUtils.generateHtmlDocumentationFile();
            DialogUtils.showDialog("Uspješno generirana dokumentacija!",
                    "HTML dokumentacija je spremljena u doc/documentation.html", Alert.AlertType.INFORMATION);
        } catch (IOException e) {
            String message = "Došlo je do pogreške kod generiranja HTML dokumentacije!";
            logger.log(Level.SEVERE, message, e);
            DialogUtils.showDialog("Pogreška!", message, Alert.AlertType.ERROR);
        }
    }

    public void sendChatMessage() {
        ChatUtils.sendChatMessage(chatRemoteService, chatMessageTextField);
    }

    // ------------------------------------------------------------ tijek igre

    private void startGame(GameState gameState) {
        // Igrač 1 (ili igrač u single player igri) jedini zapisuje poteze, pa samo on briše stare
        if (!PlayerType.PLAYER_2.equals(context.getPlayerType())) {
            GameUtils.deleteGameMoves();
        }

        stopCountdown();
        GameUtils.loadGameState(gameState);
        gameInProgress = true;
        showQuestion();
    }

    private void showQuestion() {
        context.setMyAnswered(false);
        context.setOpponentAnswered(false);
        context.setRoundFinished(false);

        Question question = context.getCurrentQuestion();
        questionNumberLabel.setText("Pitanje " + (context.getQuestionIndex() + 1) + "/"
                + context.getQuestions().size() + " - " + question.getCategory());
        questionLabel.setText(question.getText());
        resultLabel.setText("");

        // pitanje Točno/Netočno ima samo dva odgovora, pa se višak gumba sakrije
        List<String> options = question.getOptions();
        for (int i = 0; i < answerButtons.length; i++) {
            if (i < options.size()) {
                answerButtons[i].setText(options.get(i));
                answerButtons[i].setVisible(true);
            } else {
                answerButtons[i].setVisible(false);
            }
        }

        disableAnswerButtons(false);
        refreshScore();
        startCountdown();
    }

    private void startCountdown() {
        stopCountdown();
        context.setSecondsLeft(context.getSecondsPerQuestion());
        timeLabel.setText("Vrijeme: " + context.getSecondsLeft());

        countdownTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> onSecondPassed()));
        countdownTimeline.setCycleCount(context.getSecondsPerQuestion());
        countdownTimeline.play();
    }

    private void stopCountdown() {
        if (countdownTimeline != null) {
            countdownTimeline.stop();
        }
    }

    private void onSecondPassed() {
        context.setSecondsLeft(context.getSecondsLeft() - 1);
        timeLabel.setText("Vrijeme: " + context.getSecondsLeft());

        if (context.getSecondsLeft() == 0) {
            if (!context.getMyAnswered()) {
                answer(null);
            }
            // kad vrijeme istekne runda je gotova, i ako protivnik nije odgovorio
            finishRound();
        }
    }

    public void answerButtonPressed(ActionEvent event) {
        if (event.getSource() instanceof Button button) {
            answer(button.getText());
        }
    }

    /**
     * Bilježi odgovor ovog igrača. selectedAnswer je null kad je isteklo vrijeme.
     */
    private void answer(String selectedAnswer) {
        if (context.getMyAnswered()) {
            return;
        }
        context.setMyAnswered(true);
        disableAnswerButtons(true);

        Question question = context.getCurrentQuestion();
        boolean correct = question.isCorrect(selectedAnswer);
        Integer points = GameUtils.calculatePoints(correct, context.getSecondsLeft(), context.getSecondsPerQuestion());
        context.setMyScore(context.getMyScore() + points);

        if (correct) {
            resultLabel.setText("Točno! +" + points);
        } else if (selectedAnswer == null) {
            resultLabel.setText("Vrijeme je isteklo! Točan odgovor: " + question.getCorrectAnswer());
        } else {
            resultLabel.setText("Netočno! Točan odgovor: " + question.getCorrectAnswer());
        }

        GameMove gameMove = new GameMove(context.getPlayerType(), context.getQuestionIndex(), question.getText(),
                selectedAnswer == null ? "-" : selectedAnswer, correct, points);

        if (!PlayerType.PLAYER_2.equals(context.getPlayerType())) {
            GameUtils.saveGameMoveWithThread(gameMove);
        }
        if (context.isMultiplayer()) {
            new Thread(() -> KvizApplication.sendRequest(gameMove)).start();
        }

        refreshScore();
        checkIfRoundIsFinished();
    }

    private void checkIfRoundIsFinished() {
        boolean opponentDone = !context.isMultiplayer() || context.getOpponentAnswered();

        if (context.getMyAnswered() && opponentDone) {
            finishRound();
        } else if (context.getMyAnswered()) {
            resultLabel.setText(resultLabel.getText() + "  Čekam protivnika...");
        }
    }

    private void finishRound() {
        if (context.getRoundFinished()) {
            return;
        }
        context.setRoundFinished(true);
        stopCountdown();

        // točan odgovor ostaje prikazan 2 sekunde, zatim ide sljedeće pitanje
        PauseTransition pause = new PauseTransition(Duration.seconds(GameUtils.RESULT_DISPLAY_SECONDS));
        pause.setOnFinished(e -> nextQuestion());
        pause.play();
    }

    private void nextQuestion() {
        if (context.getQuestionIndex() + 1 < context.getQuestions().size()) {
            context.setQuestionIndex(context.getQuestionIndex() + 1);
            showQuestion();
        } else {
            gameOver();
        }
    }

    private void gameOver() {
        gameInProgress = false;
        stopCountdown();
        disableAnswerButtons(true);
        questionLabel.setText("Kraj igre!");
        timeLabel.setText("");
        refreshScore();

        String message;
        if (!context.isMultiplayer()) {
            message = "Osvojio si " + context.getMyScore() + " bodova.";
        } else if (context.getMyScore() > context.getOpponentScore()) {
            message = "Pobijedio si! " + context.getMyScore() + " : " + context.getOpponentScore();
        } else if (context.getMyScore() < context.getOpponentScore()) {
            message = "Izgubio si. " + context.getMyScore() + " : " + context.getOpponentScore();
        } else {
            message = "Neriješeno! " + context.getMyScore() + " : " + context.getOpponentScore();
        }

        // showAndWait nije dopušten usred animacije (PauseTransition), zato ga odgađamo s runLater
        Platform.runLater(() -> DialogUtils.showDialog("Kraj igre", message, Alert.AlertType.INFORMATION));
    }

    // ------------------------------------------------------------ poruke od protivnika (mrežna dretva)

    public static void startGameFromOpponent(GameState gameState) {
        Platform.runLater(() -> instance.startGame(gameState));
    }

    public static void opponentAnswered(GameMove gameMove) {
        Platform.runLater(() -> instance.handleOpponentMove(gameMove));
    }

    private void handleOpponentMove(GameMove gameMove) {
        context.setOpponentScore(context.getOpponentScore() + gameMove.getPoints());
        refreshScore();

        if (PlayerType.PLAYER_1.equals(context.getPlayerType())) {
            GameUtils.saveGameMoveWithThread(gameMove);
        }

        // potez za neko staro pitanje (npr. stigao nakon isteka vremena) ne utječe na trenutnu rundu
        if (gameMove.getQuestionIndex().equals(context.getQuestionIndex()) && !context.getRoundFinished()) {
            context.setOpponentAnswered(true);
            checkIfRoundIsFinished();
        }
    }

    // ------------------------------------------------------------ pomoćne metode

    private void refreshScore() {
        if (context.isMultiplayer()) {
            scoreLabel.setText("Ja: " + context.getMyScore() + "   Protivnik: " + context.getOpponentScore());
        } else {
            scoreLabel.setText("Bodovi: " + context.getMyScore());
        }
    }

    private void disableAnswerButtons(boolean disable) {
        for (Button answerButton : answerButtons) {
            answerButton.setDisable(disable);
        }
    }
}
