package it.niccolo.catalogo.framework.persistence.hibernate;

import it.niccolo.catalogo.framework.application.repository.CatalogMediaRepository;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.AuthorEntity;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.MediaEntity;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.SectionEntity;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class HibernateCatalogMediaRepository implements CatalogMediaRepository {
    private final HibernateCatalogDatabase database;

    public HibernateCatalogMediaRepository(HibernateCatalogDatabase database) {
        this.database = database;
    }

    @Override
    public Optional<CatalogMedia> findById(UUID id) {
        return database.read(session -> Optional.ofNullable(session.find(MediaEntity.class, id.toString()))
                .map(HibernateCatalogMediaRepository::toDomain));
    }

    @Override
    public List<CatalogMedia> findAll() {
        return database.read(session -> session.createSelectionQuery(
                        "from MediaEntity order by id", MediaEntity.class)
                .getResultList().stream().map(HibernateCatalogMediaRepository::toDomain).toList());
    }

    @Override
    public List<CatalogMedia> findByAuthorId(UUID authorId) {
        return database.read(session -> session.createSelectionQuery(
                        "select distinct m from MediaEntity m where m.author.id = :id order by m.id",
                        MediaEntity.class).setParameter("id", authorId.toString()).getResultList()
                .stream().map(HibernateCatalogMediaRepository::toDomain).toList());
    }

    @Override
    public List<CatalogMedia> findBySectionId(UUID sectionId) {
        return database.read(session -> session.createSelectionQuery(
                        "select distinct m from MediaEntity m join m.sections s where s.id = :id order by m.id",
                        MediaEntity.class).setParameter("id", sectionId.toString()).getResultList()
                .stream().map(HibernateCatalogMediaRepository::toDomain).toList());
    }

    @Override
    public void save(CatalogMedia media) {
        database.write(session -> {
            MediaEntity entity = new MediaEntity();
            entity.id = media.id().toString();
            entity.filePath = media.filePath().toString();
            entity.title = media.title();
            entity.description = media.description();
            entity.coverPath = media.coverPath() == null ? null : media.coverPath().toString();
            entity.coverColorHex = media.coverColorHex();
            entity.author = media.authorId()
                    .map(id -> session.getReference(AuthorEntity.class, id.toString())).orElse(null);
            entity.sections = media.sectionIds().stream()
                    .map(id -> session.getReference(SectionEntity.class, id.toString()))
                    .collect(Collectors.toSet());
            session.merge(entity);
            return null;
        });
    }

    private static CatalogMedia toDomain(MediaEntity entity) {
        Set<UUID> sectionIds = entity.sections.stream()
                .map(section -> UUID.fromString(section.id)).collect(Collectors.toSet());
        return new CatalogMedia(UUID.fromString(entity.id), Path.of(entity.filePath), entity.title,
                entity.description, entity.coverPath == null ? null : Path.of(entity.coverPath),
                entity.author == null ? null : UUID.fromString(entity.author.id), sectionIds, entity.coverColorHex);
    }
}
