package it.niccolo.catalogo.framework.persistence.hibernate;

import it.niccolo.catalogo.framework.application.repository.CatalogAuthorRepository;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.AuthorEntity;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class HibernateCatalogAuthorRepository implements CatalogAuthorRepository {
    private final HibernateCatalogDatabase database;

    public HibernateCatalogAuthorRepository(HibernateCatalogDatabase database) {
        this.database = database;
    }

    @Override
    public Optional<CatalogAuthor> findById(UUID id) {
        return database.read(session -> Optional.ofNullable(session.find(AuthorEntity.class, id.toString()))
                .map(HibernateCatalogAuthorRepository::toDomain));
    }

    @Override
    public List<CatalogAuthor> findAll() {
        return database.read(session -> session.createSelectionQuery(
                        "from AuthorEntity order by id", AuthorEntity.class)
                .getResultList().stream().map(HibernateCatalogAuthorRepository::toDomain).toList());
    }

    @Override
    public void save(CatalogAuthor author) {
        database.write(session -> {
            AuthorEntity entity = new AuthorEntity();
            entity.id = author.id().toString();
            entity.name = author.name();
            entity.photoPath = author.photoPath() == null ? null : author.photoPath().toString();
            entity.description = author.description();
            entity.avatarColorHex = author.avatarColorHex();
            session.merge(entity);
            return null;
        });
    }

    @Override public void saveWithMedia(CatalogAuthor author, java.util.Set<UUID> ids) {
        database.write(session -> {
            AuthorEntity entity = new AuthorEntity();
            entity.id = author.id().toString();
            entity.name = author.name();
            entity.photoPath = author.photoPath() == null ? null : author.photoPath().toString();
            entity.description = author.description();
            entity.avatarColorHex = author.avatarColorHex();
            AuthorEntity saved = session.merge(entity);
            for (var item : session.createSelectionQuery("from MediaEntity", it.niccolo.catalogo.framework.persistence.hibernate.entity.MediaEntity.class).getResultList()) {
                if (ids.contains(UUID.fromString(item.id))) item.author = saved;
                else if (item.author != null && item.author.id.equals(entity.id)) item.author = null;
            }
            return null;
        });
    }

    private static CatalogAuthor toDomain(AuthorEntity entity) {
        return new CatalogAuthor(UUID.fromString(entity.id), entity.name,
                entity.photoPath == null ? null : Path.of(entity.photoPath), entity.description, entity.avatarColorHex);
    }
}
