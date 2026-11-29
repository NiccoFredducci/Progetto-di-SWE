package it.niccolo.catalogo.framework.persistence.hibernate;

import it.niccolo.catalogo.framework.persistence.CatalogPersistenceException;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.AuthorEntity;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.MediaEntity;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.ProfileEntity;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.SectionEntity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;

/** Shared Hibernate session factory and transaction boundary for catalog repositories. */
public final class HibernateCatalogDatabase implements AutoCloseable {
    private final StandardServiceRegistry registry;
    private final SessionFactory sessionFactory;

    public HibernateCatalogDatabase(Path databaseFile) {
        Path absolute = databaseFile.toAbsolutePath();
        try {
            Path parent = absolute.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException exception) {
            throw new CatalogPersistenceException("Impossibile creare la cartella del database.", exception);
        }

        Map<String, Object> settings = new HashMap<>();
        settings.put("hibernate.connection.driver_class", "org.sqlite.JDBC");
        settings.put("hibernate.connection.url", "jdbc:sqlite:" + absolute + "?foreign_keys=on");
        settings.put("hibernate.dialect", "org.hibernate.community.dialect.SQLiteDialect");
        settings.put("hibernate.hbm2ddl.auto", "update");
        settings.put("hibernate.show_sql", "false");
        settings.put("hibernate.format_sql", "true");
        settings.put("hibernate.connection.pool_size", "1");

        registry = new StandardServiceRegistryBuilder().applySettings(settings).build();
        try {
            sessionFactory = new MetadataSources(registry)
                    .addAnnotatedClass(ProfileEntity.class)
                    .addAnnotatedClass(MediaEntity.class)
                    .addAnnotatedClass(SectionEntity.class)
                    .addAnnotatedClass(AuthorEntity.class)
                    .buildMetadata()
                    .buildSessionFactory();
        } catch (RuntimeException exception) {
            StandardServiceRegistryBuilder.destroy(registry);
            throw new CatalogPersistenceException("Impossibile inizializzare Hibernate sul database locale.", exception);
        }
    }

    public <T> T read(Function<Session, T> operation) {
        try (Session session = sessionFactory.openSession()) {
            return operation.apply(session);
        } catch (RuntimeException exception) {
            throw persistenceFailure("lettura", exception);
        }
    }

    public <T> T write(Function<Session, T> operation) {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            try {
                T result = operation.apply(session);
                transaction.commit();
                return result;
            } catch (RuntimeException exception) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw exception;
            }
        } catch (RuntimeException exception) {
            throw persistenceFailure("scrittura", exception);
        }
    }

    private CatalogPersistenceException persistenceFailure(String operation, RuntimeException cause) {
        if (cause instanceof CatalogPersistenceException persistenceException) {
            return persistenceException;
        }
        return new CatalogPersistenceException("Errore durante la " + operation + " del catalogo.", cause);
    }

    @Override
    public void close() {
        sessionFactory.close();
        StandardServiceRegistryBuilder.destroy(registry);
    }
}
