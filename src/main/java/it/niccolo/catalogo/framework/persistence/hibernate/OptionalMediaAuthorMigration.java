package it.niccolo.catalogo.framework.persistence.hibernate;

import it.niccolo.catalogo.framework.persistence.CatalogPersistenceException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Upgrades the earlier SQLite schema where media required an author. */
public final class OptionalMediaAuthorMigration {
    private OptionalMediaAuthorMigration() { }

    public static void migrateIfNeeded(Path databaseFile) {
        String url = "jdbc:sqlite:" + databaseFile.toAbsolutePath();
        try (Connection connection = DriverManager.getConnection(url)) {
            Boolean authorRequired = authorColumnIsRequired(connection);
            if (authorRequired == null || !authorRequired) return;

            try (Statement pragmas = connection.createStatement()) {
                pragmas.execute("PRAGMA foreign_keys=OFF");
                pragmas.execute("BEGIN IMMEDIATE");
                pragmas.executeUpdate("CREATE TABLE catalog_media_migration ("
                        + "id varchar(36) not null, "
                        + "cover_path varchar(4000), "
                        + "description varchar(4000), "
                        + "file_path varchar(4000) not null, "
                        + "title varchar(255) not null, "
                        + "author_id varchar(36), "
                        + "primary key (id), "
                        + "foreign key (author_id) references catalog_authors(id))");
                pragmas.executeUpdate("INSERT INTO catalog_media_migration "
                        + "(id, cover_path, description, file_path, title, author_id) "
                        + "SELECT id, cover_path, description, file_path, title, author_id "
                        + "FROM catalog_media");
                pragmas.executeUpdate("DROP TABLE catalog_media");
                pragmas.executeUpdate("ALTER TABLE catalog_media_migration RENAME TO catalog_media");
                try (ResultSet violations = pragmas.executeQuery("PRAGMA foreign_key_check")) {
                    if (violations.next()) {
                        throw new SQLException("La migrazione ha trovato relazioni non valide nel catalogo esistente.");
                    }
                }
                pragmas.execute("COMMIT");
                pragmas.execute("PRAGMA foreign_keys=ON");
            } catch (SQLException exception) {
                try (Statement rollback = connection.createStatement()) {
                    rollback.execute("ROLLBACK");
                    rollback.execute("PRAGMA foreign_keys=ON");
                } catch (SQLException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
                throw exception;
            }
        } catch (SQLException exception) {
            throw new CatalogPersistenceException("Impossibile aggiornare lo schema per rendere facoltativo l'autore del media.",
                    exception);
        }
    }

    private static Boolean authorColumnIsRequired(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet tables = statement.executeQuery(
                     "SELECT 1 FROM sqlite_master WHERE type='table' AND name='catalog_media'")) {
            if (!tables.next()) return null;
        }
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(catalog_media)")) {
            while (columns.next()) {
                if ("author_id".equalsIgnoreCase(columns.getString("name"))) {
                    return columns.getInt("notnull") != 0;
                }
            }
        }
        throw new SQLException("La tabella catalog_media non contiene author_id.");
    }
}
