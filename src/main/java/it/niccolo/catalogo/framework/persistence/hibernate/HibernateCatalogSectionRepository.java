package it.niccolo.catalogo.framework.persistence.hibernate;

import it.niccolo.catalogo.framework.application.repository.CatalogSectionRepository;
import it.niccolo.catalogo.framework.domain.CatalogSection;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.SectionEntity;
import it.niccolo.catalogo.framework.persistence.hibernate.entity.MediaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class HibernateCatalogSectionRepository implements CatalogSectionRepository {
    private final HibernateCatalogDatabase database;

    public HibernateCatalogSectionRepository(HibernateCatalogDatabase database) {
        this.database = database;
    }

    @Override
    public Optional<CatalogSection> findById(UUID id) {
        return database.read(session -> Optional.ofNullable(session.find(SectionEntity.class, id.toString()))
                .map(HibernateCatalogSectionRepository::toDomain));
    }

    @Override
    public List<CatalogSection> findAll() {
        return database.read(session -> session.createSelectionQuery(
                        "from SectionEntity order by id", SectionEntity.class)
                .getResultList().stream().map(HibernateCatalogSectionRepository::toDomain).toList());
    }

    @Override
    public boolean existsByName(String name) {
        String key = CatalogSection.normalizedName(name);
        return database.read(session -> !session.createSelectionQuery(
                        "select s.id from SectionEntity s where s.normalizedName = :name", String.class)
                .setParameter("name", key).setMaxResults(1).getResultList().isEmpty());
    }

    @Override
    public void save(CatalogSection section) {
        database.write(session -> {
            SectionEntity entity = new SectionEntity();
            entity.id = section.id().toString();
            entity.name = section.name();
            entity.normalizedName = CatalogSection.normalizedName(section.name());
            session.merge(entity);
            return null;
        });
    }

    @Override public void saveWithMedia(CatalogSection section, java.util.Set<UUID> ids) {
        database.write(session -> {
            SectionEntity entity = new SectionEntity();
            entity.id = section.id().toString(); entity.name = section.name();
            entity.normalizedName = CatalogSection.normalizedName(section.name());
            SectionEntity saved = session.merge(entity);
            for (UUID id : ids) session.find(MediaEntity.class, id.toString()).sections.add(saved);
            return null;
        });
    }

    @Override public void deleteById(UUID id) {
        database.write(session -> {
            SectionEntity section = session.find(SectionEntity.class, id.toString());
            if (section == null) return null;
            List<MediaEntity> linked = session.createSelectionQuery(
                            "select distinct m from MediaEntity m join m.sections s where s.id = :id", MediaEntity.class)
                    .setParameter("id", id.toString()).getResultList();
            linked.forEach(media -> media.sections.removeIf(member -> member.id.equals(section.id)));
            // Flush relationship changes before removing the referenced row;
            // both operations are committed or rolled back together.
            session.flush();
            session.remove(section);
            return null;
        });
    }

    private static CatalogSection toDomain(SectionEntity entity) {
        return new CatalogSection(UUID.fromString(entity.id), entity.name);
    }
}
