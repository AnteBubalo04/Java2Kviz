package hr.algebra.kviz.utils;

import hr.algebra.kviz.exception.XmlParseException;
import hr.algebra.kviz.model.MultipleChoiceQuestion;
import hr.algebra.kviz.model.Question;
import hr.algebra.kviz.model.TrueFalseQuestion;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Čita bazu pitanja (questions.xml) SAX parserom.
 */
public class QuestionUtils {

    private static final String QUESTIONS_FILE = "/hr/algebra/kviz/questions.xml";

    private QuestionUtils() {
    }

    /**
     * Učitava sva pitanja, miješa ih i vraća zadani broj pitanja.
     */
    public static List<Question> loadRandomQuestions(int numberOfQuestions) {
        List<Question> questions = loadQuestions();
        Collections.shuffle(questions);
        return new ArrayList<>(questions.subList(0, Math.min(numberOfQuestions, questions.size())));
    }

    public static List<Question> loadQuestions() {
        try (InputStream inputStream = QuestionUtils.class.getResourceAsStream(QUESTIONS_FILE)) {
            QuestionHandler handler = new QuestionHandler();
            SAXParserFactory.newInstance().newSAXParser().parse(inputStream, handler);
            return handler.questions;
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new XmlParseException("An error occured while reading the questions!", e);
        }
    }

    /**
     * SAX parser ne gradi cijeli dokument u memoriji, nego javlja događaje:
     * početak elementa, tekst i kraj elementa. Handler iz njih slaže pitanja.
     */
    private static class QuestionHandler extends DefaultHandler {

        private final List<Question> questions = new ArrayList<>();
        private final StringBuilder currentText = new StringBuilder();

        private String type;
        private String category;
        private boolean trueFalseAnswer;
        private String text;
        private String correct;
        private List<String> wrong;

        @Override
        public void startElement(String uri, String localName, String qName, Attributes attributes) {
            currentText.setLength(0);

            if ("question".equals(qName)) {
                type = attributes.getValue("type");
                category = attributes.getValue("category");
                trueFalseAnswer = Boolean.parseBoolean(attributes.getValue("answer"));
                wrong = new ArrayList<>();
            }
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            currentText.append(ch, start, length);
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            String value = currentText.toString().trim();

            switch (qName) {
                case "text" -> text = value;
                case "correct" -> correct = value;
                case "wrong" -> wrong.add(value);
                case "question" -> questions.add(createQuestion());
                default -> {
                }
            }
        }

        private Question createQuestion() {
            if ("truefalse".equals(type)) {
                return new TrueFalseQuestion(text, category, trueFalseAnswer);
            }

            List<String> options = new ArrayList<>(wrong);
            options.add(correct);
            Collections.shuffle(options);
            return new MultipleChoiceQuestion(text, category, options, correct);
        }
    }
}
