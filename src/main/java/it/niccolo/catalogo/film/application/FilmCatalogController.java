package it.niccolo.catalogo.film.application;

import it.niccolo.catalogo.framework.application.CatalogOverview;
import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import it.niccolo.catalogo.framework.domain.CatalogSection;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** Presentation-independent controller for the film specialization. */
public final class FilmCatalogController {
    private final CatalogService catalog;

    public FilmCatalogController(CatalogService catalog) { this.catalog = catalog; }

    /** A null section ID identifies a synthetic group, not a catalog section. */
    public record Row(String name, UUID sectionId, List<CatalogOverview.Entry> films) {
        public Row { films = List.copyOf(films); }
    }

    public record GenreCount(CatalogSection genre, int filmCount) { }

    public record AuthorDetails(List<CatalogMedia> films, List<GenreCount> genres) {
        public AuthorDetails {
            films = List.copyOf(films);
            genres = List.copyOf(genres);
        }
    }

    public AuthorDetails authorDetails(UUID authorId) {
        List<CatalogMedia> films = catalog.mediaByAuthor(authorId).stream()
                .sorted(Comparator.comparing(CatalogMedia::title, alphabeticalOrder())
                        .thenComparing(CatalogMedia::id)).toList();
        return new AuthorDetails(films, genreCounts(films, catalog.sections()));
    }

    public static List<GenreCount> genreCounts(List<CatalogMedia> films, List<CatalogSection> sections) {
        Map<UUID, Integer> counts = new HashMap<>();
        for (CatalogMedia film : films) {
            for (UUID sectionId : film.sectionIds()) counts.merge(sectionId, 1, Integer::sum);
        }
        return sections.stream().filter(section -> counts.containsKey(section.id()))
                .map(section -> new GenreCount(section, counts.get(section.id())))
                .sorted(Comparator.comparingInt(GenreCount::filmCount).reversed()
                        .thenComparing(count -> count.genre().name(), alphabeticalOrder())
                        .thenComparing(count -> count.genre().id())).toList();
    }

    public List<Row> rows(UUID profileId, String query) {
        FilmSearchQuery search = new FilmSearchQuery(query);
        boolean searching = !search.isEmpty();
        List<Row> rows = rows(profileId, entry -> !searching || search.rank(entry) < FilmSearchQuery.NO_MATCH, searching);
        if (!searching) return rows;
        // The framework has already sorted by title; stable sorting preserves that
        // order for equal ranks without changing the order of the genre groups.
        return rows.stream().map(row -> new Row(row.name(), row.sectionId(), row.films().stream()
                .sorted(Comparator.comparingInt(search::rank)).toList())).toList();
    }

    public static boolean isSearching(String query) { return !new FilmSearchQuery(query).isEmpty(); }

    /** Search presentation suppresses favorites and sections without matching media. */
    private List<Row> rows(UUID profileId, Predicate<CatalogOverview.Entry> matches, boolean searching) {
        CatalogOverview overview = catalog.browse(profileId, alphabeticalOrder(), matches);
        List<Row> rows = new ArrayList<>();
        if (!searching) {
            var profile = overview.profile();
            var recommended = java.util.stream.Stream.concat(
                    overview.groups().stream().flatMap(group -> group.entries().stream()),
                    overview.unsectioned().stream())
                    .filter(entry -> !profile.preferredMediaIds().contains(entry.media().id()))
                    .filter(entry -> entry.author().map(a -> profile.preferredAuthorIds().contains(a.id())).orElse(false))
                    .distinct()
                    .sorted(Comparator.comparing((CatalogOverview.Entry entry) -> entry.media().title(), alphabeticalOrder())
                            .thenComparing(entry -> entry.media().id())).toList();
            if (!recommended.isEmpty()) rows.add(new Row("Consigliati", null, recommended));
        }
        overview.groups().stream().filter(group -> !group.entries().isEmpty())
                .forEach(group -> rows.add(new Row(group.section().name(), group.section().id(), group.entries())));
        if (!overview.unsectioned().isEmpty()) {
            rows.add(new Row("Senza genere", null, overview.unsectioned()));
        }
        if (!searching) {
            if (!overview.favorites().isEmpty()) rows.add(new Row("Preferiti", null, overview.favorites()));
            overview.groups().stream().filter(group -> group.entries().isEmpty())
                    .forEach(group -> rows.add(new Row(group.section().name(), group.section().id(), group.entries())));
        }
        return List.copyOf(rows);
    }

    public void deleteSection(UUID sectionId) { catalog.deleteSection(sectionId); }

    public List<CatalogAuthor> authors() {
        return catalog.authors().stream()
                .sorted(Comparator.comparing(CatalogAuthor::name, alphabeticalOrder())
                        .thenComparing(CatalogAuthor::id)).toList();
    }

    public CatalogProfile profile(UUID profileId) {
        return catalog.profile(profileId);
    }

    public CatalogProfile setFilmFavorite(UUID profileId, UUID mediaId, boolean favorite) {
        return favorite ? catalog.preferMedia(profileId, mediaId) : catalog.unpreferMedia(profileId, mediaId);
    }

    public CatalogProfile setAuthorFavorite(UUID profileId, UUID authorId, boolean favorite) {
        return favorite ? catalog.preferAuthor(profileId, authorId) : catalog.unpreferAuthor(profileId, authorId);
    }

    static Comparator<String> alphabeticalOrder() {
        Collator collator = Collator.getInstance(Locale.ITALIAN);
        collator.setStrength(Collator.SECONDARY);
        collator.setDecomposition(Collator.CANONICAL_DECOMPOSITION);
        return collator::compare;
    }
}
