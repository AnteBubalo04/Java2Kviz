package hr.algebra.kviz.controller;

import hr.algebra.kviz.documentation.DocumentationGenerator;
import hr.algebra.kviz.model.GameConfiguration;
import hr.algebra.kviz.repository.GameConfigurationRepository;
import hr.algebra.kviz.utils.DialogUtils;
import javafx.application.HostServices;
import javafx.concurrent.Task;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

/** Akcije izbornika koje ne mijenjaju igru u tijeku: postavke i HTML dokumentacija. */
final class ToolsMenu {

    private final HostServices hostServices;
    private final GameConfigurationRepository configurationRepository;

    ToolsMenu(HostServices hostServices, GameConfigurationRepository configurationRepository) {
        this.hostServices = hostServices;
        this.configurationRepository = configurationRepository;
    }

    void changeSettings() {
        try {
            Optional<GameConfiguration> changed = SettingsDialog.edit(configurationRepository.load());
            if (changed.isPresent()) {
                configurationRepository.save(changed.get());
                DialogUtils.showInformation("Postavke", "Postavke su spremljene i vrijede od sljedeće igre.");
            }
        } catch (IOException e) {
            KvizMainController.showError("Postavke", "Postavke nije moguće spremiti", e);
        }
    }

    /** Dokumentacija se generira u pozadinskoj niti, a otvara se u JavaFX niti kad je gotova. */
    void generateDocumentation() {
        Task<Path> task = new Task<>() {
            @Override
            protected Path call() throws IOException {
                return DocumentationGenerator.generate();
            }
        };
        task.setOnSucceeded(_ -> {
            hostServices.showDocument(task.getValue().toAbsolutePath().toUri().toString());
            DialogUtils.showInformation("Dokumentacija", "HTML dokumentacija je generirana: " + task.getValue());
        });
        task.setOnFailed(_ -> KvizMainController.showError("Dokumentacija", "Dokumentaciju nije moguće generirati",
                task.getException()));
        Thread.ofVirtual().start(task);
    }
}
