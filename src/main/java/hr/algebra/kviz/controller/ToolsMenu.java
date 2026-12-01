package hr.algebra.kviz.controller;

import hr.algebra.kviz.documentation.DocumentationGenerator;
import hr.algebra.kviz.model.GameConfiguration;
import hr.algebra.kviz.repository.GameConfigurationRepository;
import hr.algebra.kviz.repository.GameMoveRepository;
import hr.algebra.kviz.utils.BackgroundTasks;
import hr.algebra.kviz.utils.DialogUtils;
import javafx.application.HostServices;

import java.io.IOException;
import java.util.Optional;

/** Akcije izbornika koje ne mijenjaju igru u tijeku: replay, postavke i HTML dokumentacija. */
final class ToolsMenu {

    private final HostServices hostServices;
    private final BackgroundTasks backgroundTasks;
    private final GameMoveRepository moveRepository;
    private final GameConfigurationRepository configurationRepository;

    ToolsMenu(HostServices hostServices, BackgroundTasks backgroundTasks,
              GameMoveRepository moveRepository, GameConfigurationRepository configurationRepository) {
        this.hostServices = hostServices;
        this.backgroundTasks = backgroundTasks;
        this.moveRepository = moveRepository;
        this.configurationRepository = configurationRepository;
    }

    void replay() {
        backgroundTasks.run(moveRepository::loadAll, moves -> {
            if (moves.isEmpty()) {
                DialogUtils.showInformation("Replay", "Nema spremljenih poteza.");
            } else {
                ReplayWindow.show(moves);
            }
        }, "Replay");
    }

    void changeSettings() {
        try {
            Optional<GameConfiguration> changed = SettingsDialog.edit(configurationRepository.load());
            if (changed.isPresent()) {
                configurationRepository.save(changed.get());
                DialogUtils.showInformation("Postavke", "Postavke su spremljene i vrijede od sljedeće igre.");
            }
        } catch (IOException e) {
            BackgroundTasks.showError("Spremanje postavki", e);
        }
    }

    void generateDocumentation() {
        backgroundTasks.run(DocumentationGenerator::generate, file -> {
            hostServices.showDocument(file.toAbsolutePath().toUri().toString());
            DialogUtils.showInformation("Dokumentacija", "HTML dokumentacija je generirana: " + file);
        }, "Generiranje dokumentacije");
    }
}
