package hr.algebra.kviz.documentation;

import java.io.IOException;
import java.lang.module.ModuleReader;
import java.lang.module.ResolvedModule;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/** Pronalazi nazive svih klasa aplikacije — i kad se pokreće kao modul, i kad je na classpathu (testovi). */
public final class ClassScanner {

    private static final String CLASS_SUFFIX = ".class";

    private ClassScanner() {
    }

    public static List<String> findApplicationClassNames() throws IOException {
        Module module = ClassScanner.class.getModule();
        try (Stream<String> resources = module.isNamed() ? listModule(module) : listClasspathRoot()) {
            // Stream je već zatvoren kad izađemo iz try bloka, zato ga odmah pretvaramo u listu.
            return resources
                    .filter(resource -> resource.endsWith(CLASS_SUFFIX) && !resource.endsWith("module-info.class"))
                    .map(resource -> resource.substring(0, resource.length() - CLASS_SUFFIX.length())
                            .replace('/', '.').replace('\\', '.'))
                    .sorted()
                    .toList();
        }
    }

    /** Sadržaj modula čitamo preko ModuleReader-a — radi jednako iz mape i iz JAR datoteke. */
    private static Stream<String> listModule(Module module) throws IOException {
        ResolvedModule resolved = module.getLayer().configuration().findModule(module.getName()).orElseThrow();
        ModuleReader reader = resolved.reference().open();
        return reader.list().onClose(() -> closeQuietly(reader));
    }

    private static Stream<String> listClasspathRoot() throws IOException {
        try {
            Path root = Path.of(ClassScanner.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Files.walk(root).filter(Files::isRegularFile).map(path -> root.relativize(path).toString());
        } catch (URISyntaxException e) {
            throw new IOException("Nije moguće odrediti lokaciju klasa aplikacije", e);
        }
    }

    private static void closeQuietly(ModuleReader reader) {
        try {
            reader.close();
        } catch (IOException e) {
            throw new IllegalStateException("Zatvaranje ModuleReader-a nije uspjelo", e);
        }
    }
}
