package it.niccolo.catalogo.framework.persistence.memory;

import it.niccolo.catalogo.framework.application.repository.CatalogSectionRepository;
import it.niccolo.catalogo.framework.domain.CatalogSection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryCatalogSectionRepository implements CatalogSectionRepository {
    private final Map<UUID, CatalogSection> sections = new LinkedHashMap<>();
    private final InMemoryCatalogMediaRepository media;

    public InMemoryCatalogSectionRepository(InMemoryCatalogMediaRepository media) {
        this.media = java.util.Objects.requireNonNull(media);
    }

    @Override public Optional<CatalogSection> findById(UUID id) { return Optional.ofNullable(sections.get(id)); }
    @Override public List<CatalogSection> findAll() { return new ArrayList<>(sections.values()); }
    @Override public boolean existsByName(String name) {
        return sections.values().stream().anyMatch(section -> CatalogSection.namesEqual(section.name(), name));
    }
    @Override public void save(CatalogSection section) { sections.put(section.id(), section); }
    @Override public void saveWithMedia(CatalogSection section, java.util.Set<UUID> ids) {
        save(section);
        for (var item : media.findAll()) if (ids.contains(item.id())) media.save(item.withSection(section.id()));
    }
    @Override public void deleteById(UUID id) {
        media.removeSection(id);
        sections.remove(id);
    }
}
