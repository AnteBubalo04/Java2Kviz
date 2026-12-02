package hr.algebra.kviz.documentation;

import java.io.IOException;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Generira HTML dokumentaciju klasa aplikacije korištenjem refleksije. */
public final class DocumentationGenerator {

    public static final Path DEFAULT_FILE = Path.of("doc", "documentation.html");

    private static final String PAGE = """
            <!DOCTYPE html>
            <html lang="hr">
            <head>
            <meta charset="UTF-8">
            <title>Dokumentacija — Java2 Kviz</title>
            <style>
              body { font-family: system-ui, sans-serif; margin: 2rem auto; max-width: 60rem; }
              h2 { border-bottom: 3px solid #c2185b; padding-bottom: .2rem; }
              code { background: #f4f4f4; padding: .1rem .3rem; }
              li { margin: .2rem 0; }
            </style>
            </head>
            <body>
            <h1>Dokumentacija aplikacije Java2 Kviz</h1>
            <p>Generirano: %s · broj klasa: %d</p>
            %s
            </body>
            </html>
            """;

    private DocumentationGenerator() {
    }

    /** Dokumentacija svih klasa aplikacije zapisana u {@link #DEFAULT_FILE}. */
    public static Path generate() throws IOException {
        List<Class<?>> classes = loadClasses(ClassScanner.findApplicationClassNames());
        Files.createDirectories(DEFAULT_FILE.toAbsolutePath().getParent());
        return Files.writeString(DEFAULT_FILE, toHtml(classes));
    }

    public static String toHtml(List<Class<?>> classes) {
        String sections = classes.stream().map(DocumentationGenerator::section).collect(Collectors.joining("\n"));
        String generatedAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm"));
        return PAGE.formatted(generatedAt, classes.size(), sections);
    }

    private static List<Class<?>> loadClasses(List<String> classNames) throws IOException {
        ClassLoader loader = DocumentationGenerator.class.getClassLoader();
        try {
            List<Class<?>> classes = new ArrayList<>();
            for (String name : classNames) {
                // false = klasa se učitava, ali se ne inicijalizira (ne izvode se static blokovi)
                Class<?> clazz = Class.forName(name, false, loader);
                if (!clazz.isAnonymousClass() && !clazz.isSynthetic()) {
                    classes.add(clazz);
                }
            }
            return classes;
        } catch (ClassNotFoundException e) {
            throw new IOException("Klasa nije pronađena: " + e.getMessage(), e);
        }
    }

    private static String section(Class<?> clazz) {
        StringBuilder html = new StringBuilder("<h2>")
                .append(escape(declaration(clazz))).append("</h2>\n");
        if (clazz.isRecord()) {
            list(html, "Komponente recorda", clazz.getRecordComponents(), DocumentationGenerator::describeComponent);
        }
        if (clazz.isEnum()) {
            list(html, "Konstante", clazz.getEnumConstants(), Object::toString);
        }
        list(html, "Varijable", Arrays.stream(clazz.getDeclaredFields())
                .filter(field -> !field.isSynthetic() && !field.isEnumConstant()).toArray(Field[]::new),
                DocumentationGenerator::describeField);
        list(html, "Konstruktori", clazz.getDeclaredConstructors(),
                constructor -> describe(constructor, clazz.getSimpleName(), null));
        list(html, "Metode", Arrays.stream(clazz.getDeclaredMethods())
                .filter(method -> !method.isSynthetic() && !method.isBridge()).toArray(Method[]::new),
                method -> describe(method, method.getName(), typeName(method.getGenericReturnType())));
        return html.toString();
    }

    private static <T> void list(StringBuilder html, String title, T[] items, Function<T, String> describer) {
        if (items.length == 0) {
            return;
        }
        html.append("<h3>").append(title).append("</h3>\n<ul>\n");
        Arrays.stream(items).map(describer)
                .forEach(text -> html.append("<li><code>").append(escape(text)).append("</code></li>\n"));
        html.append("</ul>\n");
    }

    private static String declaration(Class<?> clazz) {
        int modifiers = clazz.getModifiers() & ~Modifier.INTERFACE;
        if (clazz.isInterface()) {
            modifiers &= ~Modifier.ABSTRACT;
        }
        String kind = kindOf(clazz);
        String sealed = clazz.isSealed() ? "sealed " : "";
        String permits = clazz.isSealed()
                ? " permits " + Arrays.stream(clazz.getPermittedSubclasses()).map(DocumentationGenerator::typeName)
                        .collect(Collectors.joining(", "))
                : "";
        return (Modifier.toString(modifiers) + " " + sealed + kind + " " + typeName(clazz)).strip() + permits;
    }

    private static String kindOf(Class<?> clazz) {
        if (clazz.isRecord()) {
            return "record";
        }
        if (clazz.isEnum()) {
            return "enum";
        }
        return clazz.isInterface() ? "interface" : "class";
    }

    private static String describeComponent(RecordComponent component) {
        return typeName(component.getGenericType()) + " " + component.getName();
    }

    private static String describeField(Field field) {
        return (Modifier.toString(field.getModifiers()) + " "
                + typeName(field.getGenericType()) + " " + field.getName()).strip();
    }

    private static String describe(Executable executable, String name, String returnType) {
        String parameters = Arrays.stream(executable.getParameters())
                .map(DocumentationGenerator::describeParameter)
                .collect(Collectors.joining(", "));
        String prefix = Modifier.toString(executable.getModifiers()) + " " + (returnType == null ? "" : returnType + " ");
        return (prefix + name + "(" + parameters + ")").strip();
    }

    /** Imena parametara dostupna su jer se projekt prevodi s opcijom {@code -parameters} (vidi pom.xml). */
    private static String describeParameter(Parameter parameter) {
        return typeName(parameter.getParameterizedType()) + " " + parameter.getName();
    }

    /** Skraćuje puno ime tipa: {@code java.util.List<hr.algebra.kviz.model.Question>} → {@code List<Question>}. */
    private static String typeName(Type type) {
        return type.getTypeName().replaceAll("\\b(?:[a-z][a-z0-9_]*+\\.)++", "").replace('$', '.');
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
