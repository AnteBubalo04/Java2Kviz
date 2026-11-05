package hr.algebra.kviz.utils;

import hr.algebra.kviz.exception.ReflectionException;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

/**
 * Generira HTML dokumentaciju svih klasa aplikacije pomoću Reflection API-ja.
 */
public class DocumentationUtils {

    private DocumentationUtils() {
    }

    private static final String PATH_WITH_CLASSES = "target/classes/";
    private static final String HTML_DOCUMENTATION_FILE_NAME = "doc/documentation.html";
    private static final String CLASS_FILE_NAME_EXTENSION = ".class";

    public static void generateHtmlDocumentationFile() throws IOException {
        Path start = Paths.get(PATH_WITH_CLASSES);
        try (Stream<Path> stream = Files.walk(start, Integer.MAX_VALUE)) {
            List<String> classList = stream
                    .filter(f -> f.getFileName().toString().endsWith(CLASS_FILE_NAME_EXTENSION)
                            && Character.isUpperCase(f.getFileName().toString().charAt(0)))
                    .map(String::valueOf)
                    .sorted()
                    .toList();

            String htmlString = generateHtmlDocumentationCode(classList);

            Files.createDirectories(Path.of(HTML_DOCUMENTATION_FILE_NAME).getParent());
            Files.writeString(Path.of(HTML_DOCUMENTATION_FILE_NAME), htmlString);
        }
    }

    private static String generateHtmlDocumentationCode(List<String> classList) {
        StringBuilder htmlBuilder = new StringBuilder();

        htmlBuilder.append("""
                <!DOCTYPE html>
                <html>
                <head>
                <meta charset="UTF-8">
                <title>Java2Kviz - dokumentacija</title>
                </head>
                <body>
                <h1>Popis klasa:</h1>
                """);

        for (String className : classList) {
            // "target\classes\hr\algebra\kviz\model\Question.class" -> "hr.algebra.kviz.model.Question"
            className = className
                    .substring(PATH_WITH_CLASSES.length(), className.length() - CLASS_FILE_NAME_EXTENSION.length())
                    .replace("\\", ".")
                    .replace("/", ".");

            try {
                Class<?> clazz = Class.forName(className);
                htmlBuilder.append("<h2>").append(Modifier.toString(clazz.getModifiers()))
                        .append(" ").append(className).append("</h2>\n");

                if (clazz.getSuperclass() != null && clazz.getSuperclass() != Object.class) {
                    htmlBuilder.append("<p>Nasljeđuje: ").append(clazz.getSuperclass().getName()).append("</p>\n");
                }

                appendFields(htmlBuilder, clazz);
                appendConstructors(htmlBuilder, clazz);
                appendMethods(htmlBuilder, clazz);
            } catch (ClassNotFoundException e) {
                throw new ReflectionException(
                        "Exception during reflection action before generating the HTML documentation!", e);
            }
        }

        htmlBuilder.append("""
                </body>
                </html>""");

        return htmlBuilder.toString();
    }

    private static void appendFields(StringBuilder htmlBuilder, Class<?> clazz) {
        if (clazz.getDeclaredFields().length > 0) {
            htmlBuilder.append("<h3>Varijable:</h3>\n<ul>\n");
            for (Field field : clazz.getDeclaredFields()) {
                htmlBuilder.append("<li>").append(escape(field.toString())).append("</li>\n");
            }
            htmlBuilder.append("</ul>\n");
        }
    }

    private static void appendConstructors(StringBuilder htmlBuilder, Class<?> clazz) {
        if (clazz.getDeclaredConstructors().length > 0) {
            htmlBuilder.append("<h3>Konstruktori:</h3>\n<ul>\n");
            for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
                htmlBuilder.append("<li>").append(escape(constructor.toString())).append("</li>\n");
            }
            htmlBuilder.append("</ul>\n");
        }
    }

    private static void appendMethods(StringBuilder htmlBuilder, Class<?> clazz) {
        if (clazz.getDeclaredMethods().length > 0) {
            htmlBuilder.append("<h3>Metode:</h3>\n<ul>\n");
            for (Method method : clazz.getDeclaredMethods()) {
                htmlBuilder.append("<li>").append(escape(method.toString())).append("</li>\n");
            }
            htmlBuilder.append("</ul>\n");
        }
    }

    // generički tipovi (npr. List<String>) sadrže < i > koje HTML inače shvati kao tagove
    private static String escape(String text) {
        return text.replace("<", "&lt;").replace(">", "&gt;");
    }
}
