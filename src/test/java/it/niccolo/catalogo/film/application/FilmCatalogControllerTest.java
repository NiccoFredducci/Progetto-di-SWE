package it.niccolo.catalogo.film.application;

import static org.junit.jupiter.api.Assertions.*;

import it.niccolo.catalogo.framework.application.CatalogOverview;
import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import it.niccolo.catalogo.framework.persistence.memory.InMemoryCatalogAuthorRepository;
import it.niccolo.catalogo.framework.persistence.memory.InMemoryCatalogMediaRepository;
import it.niccolo.catalogo.framework.persistence.memory.InMemoryCatalogProfileRepository;
import it.niccolo.catalogo.framework.persistence.memory.InMemoryCatalogSectionRepository;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FilmCatalogControllerTest {
    private final InMemoryCatalogMediaRepository mediaRepository = new InMemoryCatalogMediaRepository();
    private final CatalogService catalog = new CatalogService(new InMemoryCatalogProfileRepository(),
            mediaRepository, new InMemoryCatalogSectionRepository(mediaRepository), new InMemoryCatalogAuthorRepository(mediaRepository));
    private final FilmCatalogController controller = new FilmCatalogController(catalog);
    private final UUID profile = catalog.createProfile("Ada").id();
    private final UUID other = catalog.createProfile("Bruno").id();

    @Test
    @DisplayName("Consigliati personali, senza duplicati o preferiti, nascosti nella ricerca")
    void consigliati() {
        var author = catalog.addAuthor(CatalogAuthor.create("Rossi"));
        UUID a = catalog.createSection("Azione").id();
        UUID b = catalog.createSection("Dramma").id();
        var first = film("Alba", null, author.id(), a, b);
        var second = film("Zeta", null, author.id());
        film("Altro", null, null, a);
        controller.setAuthorFavorite(profile, author.id(), true);
        var rows = controller.rows(profile, "");
        assertEquals("Consigliati", rows.getFirst().name());
        assertNull(rows.getFirst().sectionId());
        assertEquals(List.of("Alba", "Zeta"), titles(rows.getFirst()));
        assertFalse(names(controller.rows(other, "")).contains("Consigliati"));
        assertFalse(names(controller.rows(profile, "Alba")).contains("Consigliati"));
        controller.setFilmFavorite(profile, first.id(), true);
        assertEquals(List.of("Zeta"), titles(controller.rows(profile, "").getFirst()));
        controller.setFilmFavorite(profile, second.id(), true);
        assertFalse(names(controller.rows(profile, "")).contains("Consigliati"));
        controller.setFilmFavorite(profile, second.id(), false);
        controller.setAuthorFavorite(profile, author.id(), false);
        assertFalse(names(controller.rows(profile, "")).contains("Consigliati"));
    }
    @Test
    @DisplayName("I preferiti seguono i gruppi di film e precedono tutti i generi vuoti")
    void gruppiETitoliOrdinati() {
        UUID emptyZ = catalog.createSection("Western").id();
        UUID action = catalog.createSection("Azione").id();
        UUID emptyA = catalog.createSection("Animazione").id();
        UUID drama = catalog.createSection("Dramma").id();
        var z = film("Zeta", null, null, action, drama);
        var a = film("alba", null, null, drama, action);
        film("Éclissi", null, null, drama);
        film("Solo", null, null);
        controller.setFilmFavorite(profile, z.id(), true);
        controller.setFilmFavorite(profile, a.id(), true);

        var rows = controller.rows(profile, "");
        assertEquals(List.of("Azione", "Dramma", "Senza genere", "Preferiti", "Animazione", "Western"), names(rows));
        assertEquals(action, rows.get(0).sectionId());
        assertEquals(drama, rows.get(1).sectionId());
        assertNull(rows.get(2).sectionId());
        assertNull(rows.get(3).sectionId());
        assertEquals(emptyA, rows.get(4).sectionId());
        assertEquals(emptyZ, rows.get(5).sectionId());
        assertEquals(List.of("alba", "Zeta"), titles(rows.get(0)));
        assertEquals(List.of("alba", "Éclissi", "Zeta"), titles(rows.get(1)));
        assertEquals(List.of("Solo"), titles(rows.get(2)));
        assertEquals(List.of("alba", "Zeta"), titles(rows.get(3)));
        assertTrue(rows.get(4).films().isEmpty());
        assertTrue(rows.get(5).films().isEmpty());
        assertEquals(List.of("Azione", "Dramma", "Senza genere", "Animazione", "Western"), names(controller.rows(other, "")));
    }

    @Test
    @DisplayName("I dettagli autore contano un film in ogni suo genere e ordinano per conteggio e nome")
    void dettagliAutoreDalleAssociazioni() {
        UUID author = catalog.addAuthor(CatalogAuthor.create("Autrice")).id();
        UUID otherAuthor = catalog.addAuthor(CatalogAuthor.create("Autore senza opere")).id();
        UUID drama = catalog.createSection("Dramma").id();
        UUID action = catalog.createSection("Azione").id();
        UUID science = catalog.createSection("Fantascienza").id();
        catalog.createSection("Western");
        var dawn = film("Alba", null, author, drama, science);
        var night = film("Notte", null, author, drama, action);
        var dusk = film("Vespro", null, author);
        film("Altro", null, null, action);

        var details = controller.authorDetails(author);
        assertEquals(List.of(dawn, night, dusk), details.films());
        assertEquals(List.of("Dramma", "Azione", "Fantascienza"),
                details.genres().stream().map(count -> count.genre().name()).toList());
        assertEquals(List.of(2, 1, 1), details.genres().stream().map(FilmCatalogController.GenreCount::filmCount).toList());
        assertTrue(controller.authorDetails(otherAuthor).films().isEmpty());
        assertTrue(controller.authorDetails(otherAuthor).genres().isEmpty());

        controller.deleteSection(drama);
        assertEquals(List.of("Azione", "Fantascienza"), controller.authorDetails(author).genres().stream()
                .map(count -> count.genre().name()).toList());
    }

    @Test
    @DisplayName("Ricerca per titolo, autore e descrizione: priorità per campo e ordine alfabetico a parità")
    void ricercaOrdinaPerMiglioreCorrispondenza() {
        UUID drama = catalog.createSection("Dramma").id();
        UUID science = catalog.createSection("Fantascienza").id();
        catalog.createSection("Solare");
        UUID author = catalog.addAuthor(CatalogAuthor.create("Sole Rossi")).id();
        film("Alba", "Sole nel cielo", null, drama);
        film("Brina", null, author, drama);
        film("Zeta sole", "sole", author, drama, science);
        film("Asole", null, null, drama);
        film("Cielo", null, author, drama);
        film("Ombra", null, null, science);
        film("Sole isolato", null, null);
        var favorite = film("Notte", null, null, drama);
        controller.setFilmFavorite(profile, favorite.id(), true);

        var rows = controller.rows(profile, "  SoLe  ");
        assertEquals(List.of("Dramma", "Fantascienza", "Senza genere"), names(rows));
        assertEquals(List.of("Asole", "Zeta sole", "Brina", "Cielo", "Alba"), titles(rows.get(0)));
        assertEquals(List.of("Zeta sole"), titles(rows.get(1)));
        assertEquals(List.of("Sole isolato"), titles(rows.get(2)));
        assertTrue(controller.rows(profile, "inesistente").isEmpty());
        assertEquals(names(controller.rows(profile, "")), names(controller.rows(profile, "   ")));
    }

    @Test
    @DisplayName("La ricerca parziale ignora maiuscole, accenti e forme Unicode equivalenti")
    void ricercaIgnoraAccenti() {
        film("Caffè", null, null);
        film("Caffe", null, null);
        assertEquals(List.of("Caffe", "Caffè"), titles(controller.rows(profile, "FFe\u0300").getFirst()));
        assertEquals(List.of("Caffe", "Caffè"), titles(controller.rows(profile, "FFE").getFirst()));
        assertEquals(2, controller.rows(profile, "CAFF").getFirst().films().size());
    }

    @Test
    @DisplayName("La ricerca richiede tutti i termini, senza ordine, spazi ridondanti o punteggiatura")
    void ricercaFlessibileConTuttiITermini() {
        film("Zeta sole", null, null);
        film("Sole", null, null);
        film("L'avventura lontana", null, null);
        assertEquals(List.of("Zeta sole"), titles(controller.rows(profile, "Zeta  sole").getFirst()));
        assertEquals(List.of("Zeta sole"), titles(controller.rows(profile, "SOLE\u00a0ZÉTA").getFirst()));
        assertEquals(List.of("Zeta sole"), titles(controller.rows(profile, "zeta-sole").getFirst()));
        assertEquals(List.of("L'avventura lontana"), titles(controller.rows(profile, "lavventura").getFirst()));
        assertTrue(controller.rows(profile, "sole inesistente").isEmpty());
        assertFalse(FilmCatalogController.isSearching("  - !  "));
    }

    @Test
    @DisplayName("Le corrispondenze complete nei singoli campi precedono i termini distribuiti fra campi")
    void ricercaCombinataFraCampi() {
        UUID author = catalog.addAuthor(CatalogAuthor.create("Rossi")).id();
        film("Sole", null, author);
        film("Zeta Sole Rossi", null, null);
        film("Alba", "Rossi sole", null);
        assertEquals(List.of("Zeta Sole Rossi", "Alba", "Sole"),
                titles(controller.rows(profile, "rossi sole").getFirst()));
    }

    @Test
    @DisplayName("Eliminare un genere rimuove solo le associazioni e aggiorna la consultazione")
    void eliminazioneGenereAggiornaConsultazione() {
        UUID drama = catalog.createSection("Dramma").id();
        UUID adventure = catalog.createSection("Avventura").id();
        UUID empty = catalog.createSection("Vuoto").id();
        var single = film("Solo", null, null, drama);
        var shared = film("Due", null, null, drama, adventure);
        controller.setFilmFavorite(profile, single.id(), true);
        controller.deleteSection(drama);
        controller.deleteSection(empty);
        var rows = controller.rows(profile, "");
        assertEquals(List.of("Avventura", "Senza genere", "Preferiti"), names(rows));
        assertEquals(List.of("Due"), titles(rows.getFirst()));
        assertEquals(List.of("Solo"), titles(rows.get(1)));
        assertEquals(List.of("Solo"), titles(rows.getLast()));
        assertEquals(Set.of(adventure), catalog.media().stream().filter(m -> m.id().equals(shared.id())).findFirst().orElseThrow().sectionIds());
        assertEquals(2, catalog.media().size());
        assertThrows(it.niccolo.catalogo.framework.application.CatalogEntityNotFoundException.class, () -> controller.deleteSection(drama));
        assertDoesNotThrow(() -> catalog.createSection("Dramma"));
    }

    @Test
    @DisplayName("Le preferenze di film e autori cambiano solo per il profilo attivo")
    void preferenzePersonaliEVisteAggiornate() {
        UUID author = catalog.addAuthor(CatalogAuthor.create("Autore")).id();
        var movie = film("Film", null, author);
        controller.setFilmFavorite(profile, movie.id(), true);
        controller.setAuthorFavorite(profile, author, true);
        assertEquals(List.of("Senza genere", "Preferiti"), names(controller.rows(profile, "")));
        assertEquals(List.of("Senza genere"), names(controller.rows(other, "")));
        assertEquals(Set.of(author), controller.profile(profile).preferredAuthorIds());
        assertTrue(controller.profile(other).preferredAuthorIds().isEmpty());
        controller.setFilmFavorite(profile, movie.id(), false);
        controller.setAuthorFavorite(profile, author, false);
        assertEquals(List.of("Senza genere"), names(controller.rows(profile, "")));
        assertTrue(controller.profile(profile).preferredAuthorIds().isEmpty());
        assertEquals(1, catalog.media().size());
        assertEquals(1, catalog.authors().size());
    }

    @Test
    @DisplayName("Il framework restituisce sezioni vuote anche filtrando; il chiamante decide l'ordinamento")
    void proiezioneGenericaNonImponePoliticaFilm() {
        UUID a = catalog.createSection("A").id();
        UUID z = catalog.createSection("Z").id();
        UUID author = catalog.addAuthor(CatalogAuthor.create("Autore")).id();
        film("Elemento A", null, author, a, z);
        film("Elemento B", null, null, a);
        CatalogOverview overview = catalog.browse(profile, java.util.Comparator.reverseOrder(),
                entry -> entry.author().isPresent());
        assertEquals(List.of("Z", "A"), overview.groups().stream().map(g -> g.section().name()).toList());
        assertEquals(List.of("Z", "A"), overview.groups().getFirst().entries().getFirst().sections().stream()
                .map(section -> section.name()).toList());
        assertEquals(1, overview.groups().getLast().entries().size());
        assertEquals(2, catalog.browse(profile, java.util.Comparator.naturalOrder(), entry -> false).groups().size());
        assertTrue(catalog.browse(profile, java.util.Comparator.naturalOrder(), entry -> false).groups().stream()
                .allMatch(g -> g.entries().isEmpty()));
        assertThrows(UnsupportedOperationException.class, () -> overview.groups().clear());
    }

    private CatalogMedia film(String title, String description, UUID author, UUID... sections) {
        return catalog.addMedia(new CatalogMedia(UUID.randomUUID(), Path.of("sample.bin"), title, description,
                null, author, Set.of(sections)));
    }

    private static List<String> names(List<FilmCatalogController.Row> rows) {
        return rows.stream().map(FilmCatalogController.Row::name).toList();
    }
    private static List<String> titles(FilmCatalogController.Row row) {
        return row.films().stream().map(entry -> entry.media().title()).toList();
    }
}
