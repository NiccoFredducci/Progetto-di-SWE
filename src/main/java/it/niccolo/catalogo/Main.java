package it.niccolo.catalogo;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.persistence.hibernate.HibernateCatalogAuthorRepository;
import it.niccolo.catalogo.framework.persistence.hibernate.HibernateCatalogDatabase;
import it.niccolo.catalogo.framework.persistence.hibernate.HibernateCatalogMediaRepository;
import it.niccolo.catalogo.framework.persistence.hibernate.HibernateCatalogProfileRepository;
import it.niccolo.catalogo.framework.persistence.hibernate.HibernateCatalogSectionRepository;
import it.niccolo.catalogo.framework.persistence.hibernate.LegacyProfileImporter;
import it.niccolo.catalogo.framework.persistence.hibernate.OptionalMediaAuthorMigration;
import it.niccolo.catalogo.ui.CatalogApplicationWindow;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Desktop entry point. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        final HibernateCatalogDatabase database;
        final CatalogService catalog;
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            Path databaseFile = Path.of("data", "catalogo.db");
            Files.createDirectories(databaseFile.toAbsolutePath().getParent());
            OptionalMediaAuthorMigration.migrateIfNeeded(databaseFile);
            database = new HibernateCatalogDatabase(databaseFile);
            HibernateCatalogProfileRepository profiles = new HibernateCatalogProfileRepository(database);
            LegacyProfileImporter.importIfPresent(databaseFile, profiles);
            catalog = new CatalogService(profiles,
                    new HibernateCatalogMediaRepository(database),
                    new HibernateCatalogSectionRepository(database),
                    new HibernateCatalogAuthorRepository(database));
        } catch (RuntimeException | java.io.IOException | javax.swing.UnsupportedLookAndFeelException
                 | ClassNotFoundException | InstantiationException | IllegalAccessException exception) {
            exception.printStackTrace(System.err);
            JOptionPane.showMessageDialog(null,
                    "Non è stato possibile avviare l'applicazione.\n" + exception.getMessage(),
                    "Errore di avvio", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> new CatalogApplicationWindow(catalog, database::close)
                .setVisible(true));
    }
}
