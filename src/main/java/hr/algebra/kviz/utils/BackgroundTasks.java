package hr.algebra.kviz.utils;

import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Sporiji poslovi (učitavanje pitanja, poteza, generiranje dokumentacije) izvode se u pozadinskoj
 * (virtualnoj) niti, kako se sučelje ne bi "zamrznulo". Rezultat se obrađuje u JavaFX niti.
 */
public final class BackgroundTasks implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(BackgroundTasks.class);

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public <T> void run(Callable<T> task, Consumer<T> onSuccess, String title) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return task.call();
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }, executor).whenComplete((result, error) -> Platform.runLater(() -> {
            if (error == null) {
                onSuccess.accept(result);
            } else {
                showError(title, error.getCause() == null ? error : error.getCause());
            }
        }));
    }

    public static void showError(String title, Throwable error) {
        log.error(title, error);
        DialogUtils.showError(title, title + " nije uspjelo: " + error.getMessage());
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
