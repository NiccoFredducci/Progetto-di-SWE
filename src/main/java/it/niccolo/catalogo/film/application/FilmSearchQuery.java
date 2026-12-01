package it.niccolo.catalogo.film.application;

import it.niccolo.catalogo.framework.application.CatalogOverview;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Forgiving, word-based search for the film specialization. */
final class FilmSearchQuery {
    static final int NO_MATCH = 4;
    private final List<String> terms;

    FilmSearchQuery(String query) {
        String normalized = normalize(query);
        terms = normalized.isEmpty() ? List.of() : Arrays.stream(normalized.split(" ")).distinct().toList();
    }

    boolean isEmpty() { return terms.isEmpty(); }

    int rank(CatalogOverview.Entry entry) {
        String title = normalize(entry.media().title());
        String author = entry.author().map(a -> normalize(a.name())).orElse("");
        String description = normalize(entry.media().description());
        if (matches(title)) return 0;
        if (matches(author)) return 1;
        if (matches(description)) return 2;
        // A combined query (e.g. part of a title plus the author's surname)
        // is useful, but a complete match in a single field ranks first.
        if (terms.stream().allMatch(term -> contains(title, term)
                || contains(author, term) || contains(description, term))) return 3;
        return NO_MATCH;
    }

    private boolean matches(String text) { return terms.stream().allMatch(term -> contains(text, term)); }

    private static boolean contains(String text, String term) {
        // The compact form also accepts missing spaces around apostrophes,
        // hyphens and other punctuation (e.g. l'avventura / lavventura).
        return text.contains(term) || text.replace(" ", "").contains(term);
    }

    private static String normalize(String text) {
        if (text == null) return "";
        return Normalizer.normalize(text, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT)
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }
}
