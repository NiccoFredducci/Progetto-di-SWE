package it.niccolo.catalogo.framework.application;

import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import it.niccolo.catalogo.framework.domain.CatalogSection;
import java.util.List;
import java.util.Optional;

/** Read-only projection of a shared catalog for one profile, independent of presentation. */
public record CatalogOverview(CatalogProfile profile, List<Entry> favorites,
                              List<Group> groups, List<Entry> unsectioned) {
    public CatalogOverview {
        favorites = List.copyOf(favorites);
        groups = List.copyOf(groups);
        unsectioned = List.copyOf(unsectioned);
    }

    public record Entry(CatalogMedia media, Optional<CatalogAuthor> author,
                        List<CatalogSection> sections) {
        public Entry {
            sections = List.copyOf(sections);
        }
    }

    public record Group(CatalogSection section, List<Entry> entries) {
        public Group {
            entries = List.copyOf(entries);
        }
    }
}
