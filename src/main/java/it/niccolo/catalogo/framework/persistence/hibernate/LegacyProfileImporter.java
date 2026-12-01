package it.niccolo.catalogo.framework.persistence.hibernate;

import it.niccolo.catalogo.framework.application.repository.CatalogProfileRepository;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import it.niccolo.catalogo.framework.persistence.CatalogPersistenceException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One-time, idempotent import of profiles from the previous JDBC users table. */
public final class LegacyProfileImporter {
    private static final String MIGRATION_KEY = "legacy-users-to-catalog-profiles-v1";

    private LegacyProfileImporter() { }

    public static void importIfPresent(Path databaseFile, CatalogProfileRepository profiles) {
        String jdbcUrl = "jdbc:sqlite:" + databaseFile.toAbsolutePath() + "?foreign_keys=on";
        List<LegacyUser> users;
        try (Connection connection = DriverManager.getConnection(jdbcUrl)) {
            if (!tableExists(connection, "users")) {
                return;
            }
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS catalog_migrations ("
                        + "migration_key TEXT PRIMARY KEY NOT NULL)");
            }
            try (PreparedStatement check = connection.prepareStatement(
                    "SELECT 1 FROM catalog_migrations WHERE migration_key = ?")) {
                check.setString(1, MIGRATION_KEY);
                try (ResultSet result = check.executeQuery()) {
                    if (result.next()) {
                        return;
                    }
                }
            }
            users = readUsers(connection);
        } catch (SQLException exception) {
            throw new CatalogPersistenceException("Impossibile leggere i profili preesistenti.", exception);
        }

        for (LegacyUser user : users) {
            if (user.name() == null || user.name().isBlank()) {
                continue;
            }
            UUID id = UUID.nameUUIDFromBytes(("catalog-profile-from-legacy-user:" + user.id())
                    .getBytes(StandardCharsets.UTF_8));
            profiles.save(new CatalogProfile(id, user.name().trim(), null, null, java.util.Set.of(),
                    java.util.Set.of()));
        }

        try (Connection connection = DriverManager.getConnection(jdbcUrl);
             PreparedStatement insert = connection.prepareStatement(
                     "INSERT OR IGNORE INTO catalog_migrations(migration_key) VALUES (?)")) {
            insert.setString(1, MIGRATION_KEY);
            insert.executeUpdate();
        } catch (SQLException exception) {
            throw new CatalogPersistenceException("Impossibile completare l'importazione dei profili.", exception);
        }
    }

    private static List<LegacyUser> readUsers(Connection connection) throws SQLException {
        List<LegacyUser> users = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT id, name FROM users ORDER BY id");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                users.add(new LegacyUser(result.getLong("id"), result.getString("name")));
            }
        }
        return users;
    }

    private static boolean tableExists(Connection connection, String tableName) throws SQLException {
        try (ResultSet tables = connection.getMetaData().getTables(null, null, tableName, new String[] {"TABLE"})) {
            return tables.next();
        }
    }

    private record LegacyUser(long id, String name) { }
}
