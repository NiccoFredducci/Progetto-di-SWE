package it.niccolo.catalogo.framework.persistence.hibernate;

import it.niccolo.catalogo.framework.application.repository.CatalogProfileRepository;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.AuthorEntity;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.MediaEntity;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.ProfileEntity;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.hibernate.Session;

public final class HibernateCatalogProfileRepository implements CatalogProfileRepository {
    private final HibernateCatalogDatabase database;

    public HibernateCatalogProfileRepository(HibernateCatalogDatabase database) {
        this.database = database;
    }

    @Override
    public Optional<CatalogProfile> findById(UUID id) {
        return database.read(session -> Optional.ofNullable(session.find(ProfileEntity.class, id.toString()))
                .map(HibernateCatalogProfileRepository::toDomain));
    }

    @Override
    public List<CatalogProfile> findAll() {
        return database.read(session -> session.createSelectionQuery(
                        "from ProfileEntity order by id", ProfileEntity.class)
                .getResultList().stream().map(HibernateCatalogProfileRepository::toDomain).toList());
    }

    @Override
    public void save(CatalogProfile profile) {
        database.write(session -> {
            ProfileEntity entity = new ProfileEntity();
            entity.id = profile.id().toString();
            entity.name = profile.name();
            entity.photoPath = pathString(profile.photoPath());
            entity.avatarColor = profile.avatarColorHex();
            entity.preferredMedia = profile.preferredMediaIds().stream()
                    .map(id -> session.getReference(MediaEntity.class, id.toString()))
                    .collect(Collectors.toSet());
            entity.preferredAuthors = profile.preferredAuthorIds().stream()
                    .map(id -> session.getReference(AuthorEntity.class, id.toString()))
                    .collect(Collectors.toSet());
            session.merge(entity);
            return null;
        });
    }

    @Override
    public void deleteById(UUID id) {
        database.write(session -> {
            ProfileEntity entity = session.find(ProfileEntity.class, id.toString());
            if (entity != null) {
                session.remove(entity);
            }
            return null;
        });
    }

    private static CatalogProfile toDomain(ProfileEntity entity) {
        Set<UUID> mediaIds = entity.preferredMedia.stream()
                .map(media -> UUID.fromString(media.id)).collect(Collectors.toSet());
        Set<UUID> authorIds = entity.preferredAuthors.stream()
                .map(author -> UUID.fromString(author.id)).collect(Collectors.toSet());
        return new CatalogProfile(UUID.fromString(entity.id), entity.name, toPath(entity.photoPath),
                entity.avatarColor,
                mediaIds, authorIds);
    }

    private static String pathString(Path path) { return path == null ? null : path.toString(); }
    private static Path toPath(String path) { return path == null ? null : Path.of(path); }
}
