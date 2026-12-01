package it.niccolo.catalogo.framework.persistence.memory;

import it.niccolo.catalogo.framework.application.repository.CatalogAuthorRepository;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class InMemoryCatalogAuthorRepository implements CatalogAuthorRepository {
    private final Map<UUID, CatalogAuthor> authors = new LinkedHashMap<>();

    private final InMemoryCatalogMediaRepository media;
    public InMemoryCatalogAuthorRepository(InMemoryCatalogMediaRepository media) { this.media = java.util.Objects.requireNonNull(media); }
    @Override public void saveWithMedia(CatalogAuthor author, java.util.Set<UUID> ids) {
        save(author);
        for (var item : media.findAll()) {
            UUID prior = item.authorId().orElse(null);
            UUID next = ids.contains(item.id()) ? author.id() : author.id().equals(prior) ? null : prior;
            if (!java.util.Objects.equals(prior, next)) media.save(new it.niccolo.catalogo.framework.domain.CatalogMedia(item.id(), item.filePath(), item.title(), item.description(), item.coverPath(), next, item.sectionIds(), item.coverColorHex()));
        }
    }
    @Override public Optional<CatalogAuthor> findById(UUID id) { return Optional.ofNullable(authors.get(id)); }
    @Override public List<CatalogAuthor> findAll() { return new ArrayList<>(authors.values()); }
    @Override public void save(CatalogAuthor author) { authors.put(author.id(), author); }
}
