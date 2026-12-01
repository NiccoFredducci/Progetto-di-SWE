package it.niccolo.catalogo.framework.persistence.hibernate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.application.DuplicateCatalogSectionNameException;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import it.niccolo.catalogo.framework.domain.CatalogSection;
import it.niccolo.catalogo.framework.persistence.CatalogPersistenceException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HibernateCatalogPersistenceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    @DisplayName("Creazione e modifica dei contenuti conservano identità, associazioni e preferenze")
    void gestioneContenutiPersistente() {
        Path file = temporaryDirectory.resolve("gestione.db");
        UUID filmId, authorId, profileId, genreId;
        try (HibernateCatalogDatabase db = new HibernateCatalogDatabase(file)) {
            var service = new CatalogService(new HibernateCatalogProfileRepository(db), new HibernateCatalogMediaRepository(db),
                    new HibernateCatalogSectionRepository(db), new HibernateCatalogAuthorRepository(db));
            profileId = service.createProfile("Ada").id();
            filmId = service.addMedia(CatalogMedia.create(Path.of("film.mp4"), "Film")).id();
            genreId = service.createSection("Dramma", Set.of(filmId)).id();
            authorId = service.saveAuthorWithMedia(CatalogAuthor.create("Autore"), Set.of(filmId)).id();
            service.preferMedia(profileId, filmId);
            service.preferAuthor(profileId, authorId);
            service.addMedia(new CatalogMedia(filmId, Path.of("film.mp4"), "Titolo modificato", "Descrizione", null, authorId, Set.of(genreId), "#ABCDEF"));
            service.saveAuthorWithMedia(new CatalogAuthor(authorId, "Nome modificato", null, "Biografia", "#112233"), Set.of(filmId));
        }
        try (HibernateCatalogDatabase db = new HibernateCatalogDatabase(file)) {
            var service = new CatalogService(new HibernateCatalogProfileRepository(db), new HibernateCatalogMediaRepository(db),
                    new HibernateCatalogSectionRepository(db), new HibernateCatalogAuthorRepository(db));
            assertEquals("Titolo modificato", service.mediaByAuthor(authorId).getFirst().title());
            assertEquals("#ABCDEF", service.mediaByAuthor(authorId).getFirst().coverColorHex());
            assertEquals("#112233", service.authors().getFirst().avatarColorHex());
            assertEquals(filmId, service.mediaBySection(genreId).getFirst().id());
            assertEquals(Set.of(filmId), service.profile(profileId).preferredMediaIds());
            assertEquals(Set.of(authorId), service.profile(profileId).preferredAuthorIds());
            service.saveAuthorWithMedia(new CatalogAuthor(authorId, "Nome modificato", null, null), Set.of());
            assertTrue(service.media().getFirst().authorId().isEmpty());
            assertEquals(Set.of(genreId), service.media().getFirst().sectionIds());
        }
    }

    @Test
    @DisplayName("La cancellazione di una sezione dissocia i media in SQLite senza perdere contenuti o preferenze")
    void eliminaSezioneEConservaMediaDopoRiapertura() {
        Path file = temporaryDirectory.resolve("elimina-genere.db");
        UUID removed, retained, profile, single, shared, author;
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            var service = new CatalogService(new HibernateCatalogProfileRepository(database),
                    new HibernateCatalogMediaRepository(database), new HibernateCatalogSectionRepository(database),
                    new HibernateCatalogAuthorRepository(database));
            profile = service.createProfile("Ada").id();
            author = service.addAuthor(CatalogAuthor.create("Autore")).id();
            removed = service.createSection("Dramma").id();
            retained = service.createSection("Avventura").id();
            single = service.addMedia(new CatalogMedia(UUID.randomUUID(), Path.of("solo.mp4"), "Solo", null, null,
                    author, Set.of(removed))).id();
            shared = service.addMedia(new CatalogMedia(UUID.randomUUID(), Path.of("due.mp4"), "Due", null, null,
                    author, Set.of(removed, retained))).id();
            service.preferMedia(profile, single);
            service.preferAuthor(profile, author);
            service.deleteSection(removed);
        }
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            var service = new CatalogService(new HibernateCatalogProfileRepository(database),
                    new HibernateCatalogMediaRepository(database), new HibernateCatalogSectionRepository(database),
                    new HibernateCatalogAuthorRepository(database));
            assertEquals(1, service.sections().size());
            assertEquals(retained, service.sections().getFirst().id());
            assertEquals(2, service.media().size());
            assertEquals(Set.of(), service.media().stream().filter(m -> m.id().equals(single)).findFirst().orElseThrow().sectionIds());
            assertEquals(Set.of(retained), service.media().stream().filter(m -> m.id().equals(shared)).findFirst().orElseThrow().sectionIds());
            assertEquals(Set.of(single), service.profile(profile).preferredMediaIds());
            assertEquals(Set.of(author), service.profile(profile).preferredAuthorIds());
            assertEquals(2, service.mediaByAuthor(author).size());
            var controller = new it.niccolo.catalogo.film.application.FilmCatalogController(service);
            assertEquals(java.util.List.of("Preferiti", "Consigliati", "Avventura", "Senza genere"),
                    controller.rows(profile, "").stream().map(r -> r.name()).toList());
            assertEquals(java.util.List.of(shared), controller.rows(profile, "").get(1).films().stream().map(entry -> entry.media().id()).toList());
        }
    }

    @Test
    @DisplayName("La consultazione e le preferenze personali sono ricostruite dopo la riapertura di SQLite")
    void consultazioneEPrioritaDopoRiapertura() {
        Path file = temporaryDirectory.resolve("consultazione.db");
        UUID profile;
        UUID other;
        UUID author;
        UUID favorite;
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            var service = new CatalogService(new HibernateCatalogProfileRepository(database),
                    new HibernateCatalogMediaRepository(database), new HibernateCatalogSectionRepository(database),
                    new HibernateCatalogAuthorRepository(database));
            profile = service.createProfile("Ada").id();
            other = service.createProfile("Bruno").id();
            author = service.addAuthor(CatalogAuthor.create("Luna Rossi")).id();
            UUID drama = service.createSection("Dramma").id();
            UUID adventure = service.createSection("Avventura").id();
            service.createSection("Animazione");
            favorite = service.addMedia(new CatalogMedia(UUID.randomUUID(), Path.of("luna.mp4"), "Zeta Luna",
                    null, null, author, Set.of(drama, adventure))).id();
            service.addMedia(new CatalogMedia(UUID.randomUUID(), Path.of("alba.mp4"), "Alba", "Luna in cielo",
                    null, null, Set.of(drama)));
            service.addMedia(CatalogMedia.create(Path.of("solo.mp4"), "Solo"));
            service.preferMedia(profile, favorite);
            service.preferAuthor(profile, author);
        }
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            var service = new CatalogService(new HibernateCatalogProfileRepository(database),
                    new HibernateCatalogMediaRepository(database), new HibernateCatalogSectionRepository(database),
                    new HibernateCatalogAuthorRepository(database));
            var controller = new it.niccolo.catalogo.film.application.FilmCatalogController(service);
            assertEquals(java.util.List.of("Preferiti", "Avventura", "Dramma", "Senza genere", "Animazione"),
                    controller.rows(profile, "").stream().map(r -> r.name()).toList());
            assertEquals(java.util.List.of("Avventura", "Dramma", "Senza genere", "Animazione"),
                    controller.rows(other, "").stream().map(r -> r.name()).toList());
            assertEquals(java.util.List.of("Zeta Luna", "Alba"), controller.rows(profile, "LUNA").getLast()
                    .films().stream().map(entry -> entry.media().title()).toList());
            assertEquals(Set.of(author), controller.profile(profile).preferredAuthorIds());
            assertTrue(controller.profile(other).preferredAuthorIds().isEmpty());
            controller.setFilmFavorite(profile, favorite, false);
            controller.setAuthorFavorite(profile, author, false);
        }
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            var service = new CatalogService(new HibernateCatalogProfileRepository(database),
                    new HibernateCatalogMediaRepository(database), new HibernateCatalogSectionRepository(database),
                    new HibernateCatalogAuthorRepository(database));
            assertTrue(service.profile(profile).preferredMediaIds().isEmpty());
            assertTrue(service.profile(profile).preferredAuthorIds().isEmpty());
            assertEquals(3, service.media().size());
        }
    }

    @Test
    @DisplayName("I profili già presenti vengono importati una sola volta senza alterare la tabella originale")
    void importaProfiliLegacyInModoIdempotente() throws Exception {
        Path file = temporaryDirectory.resolve("profili-preesistenti.db");
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE users (id INTEGER PRIMARY KEY, name TEXT NOT NULL)");
            statement.executeUpdate("INSERT INTO users(id, name) VALUES (1, 'Ada'), (2, 'Linus')");
        }

        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            HibernateCatalogProfileRepository profiles = new HibernateCatalogProfileRepository(database);
            LegacyProfileImporter.importIfPresent(file, profiles);
            LegacyProfileImporter.importIfPresent(file, profiles);
            assertEquals(java.util.List.of("Ada", "Linus"),
                    profiles.findAll().stream().map(CatalogProfile::name).toList());
        }

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement statement = connection.createStatement();
             java.sql.ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM users")) {
            assertTrue(result.next());
            assertEquals(2, result.getInt(1));
        }
    }

    @Test
    @DisplayName("L'aggiornamento della cardinalità autore conserva media e associazioni esistenti")
    void migrazioneAutoreFacoltativoPreservaIContenuti() throws Exception {
        Path file = temporaryDirectory.resolve("autore-facoltativo.db");
        String authorId = UUID.randomUUID().toString();
        String sectionId = UUID.randomUUID().toString();
        String mediaId = UUID.randomUUID().toString();
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys=ON");
            statement.executeUpdate("CREATE TABLE catalog_authors (id varchar(36) primary key, "
                    + "name varchar(255) not null)");
            statement.executeUpdate("CREATE TABLE catalog_sections (id varchar(36) primary key, "
                    + "name varchar(255) not null, normalized_name varchar(255) not null unique)");
            statement.executeUpdate("CREATE TABLE catalog_media (id varchar(36) not null primary key, "
                    + "cover_path varchar(4000), description varchar(4000), "
                    + "file_path varchar(4000) not null, title varchar(255) not null, "
                    + "author_id varchar(36) not null references catalog_authors(id))");
            statement.executeUpdate("CREATE TABLE media_sections (media_id varchar(36) not null, "
                    + "section_id varchar(36) not null, primary key (media_id, section_id), "
                    + "foreign key (media_id) references catalog_media(id), "
                    + "foreign key (section_id) references catalog_sections(id))");
            statement.executeUpdate("INSERT INTO catalog_authors(id, name) VALUES ('" + authorId + "', 'Autore')");
            statement.executeUpdate("INSERT INTO catalog_sections(id, name, normalized_name) VALUES ('"
                    + sectionId + "', 'Dramma', 'dramma')");
            statement.executeUpdate("INSERT INTO catalog_media(id, file_path, title, author_id) VALUES ('"
                    + mediaId + "', 'film.mp4', 'Film esistente', '" + authorId + "')");
            statement.executeUpdate("INSERT INTO media_sections(media_id, section_id) VALUES ('"
                    + mediaId + "', '" + sectionId + "')");
        }

        OptionalMediaAuthorMigration.migrateIfNeeded(file);
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(catalog_media)")) {
            boolean foundNullableAuthor = false;
            while (columns.next()) {
                if ("author_id".equals(columns.getString("name"))) {
                    foundNullableAuthor = columns.getInt("notnull") == 0;
                }
            }
            assertTrue(foundNullableAuthor);
        }

        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            CatalogService service = service(database);
            assertEquals("Film esistente", service.media().getFirst().title());
            assertEquals(Set.of(UUID.fromString(sectionId)), service.media().getFirst().sectionIds());
            CatalogMedia withoutAuthor = service.addMedia(CatalogMedia.create(Path.of("nuovo.mp4"), "Senza autore"));
            assertTrue(withoutAuthor.authorId().isEmpty());
            assertEquals(2, service.media().size());
        }
    }

    @Test
    @DisplayName("Il catalogo e le relazioni sopravvivono alla chiusura del database")
    void catalogoERelazioniPersistonoTraSessioni() {
        Path file = temporaryDirectory.resolve("catalogo.db");
        UUID firstProfileId;
        UUID secondProfileId;
        UUID authorId;
        UUID sectionId;
        UUID secondSectionId;
        UUID mediaId;
        UUID unsectionedMediaId;

        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            CatalogService service = service(database);
            CatalogProfile first = service.createProfile("Profilo A", Path.of("avatar.png"), "#AB12EF");
            CatalogProfile second = service.createProfile("Profilo B");
            CatalogAuthor author = service.addAuthor(new CatalogAuthor(UUID.randomUUID(), "Autore",
                    Path.of("artisti/autore.png"), "Descrizione"));
            CatalogSection section = service.createSection("Dramma");
            CatalogSection secondSection = service.createSection("Classici");
            CatalogMedia media = service.addMedia(new CatalogMedia(UUID.randomUUID(),
                    Path.of("video/film.mp4"), "Film", "Trama", Path.of("poster/film.png"),
                    author.id(), Set.of(section.id(), secondSection.id())));
            CatalogMedia unsectioned = service.addMedia(
                    CatalogMedia.create(Path.of("video/altro.mp4"), "Altro"));
            service.preferMedia(first.id(), media.id());
            service.preferAuthor(first.id(), author.id());
            service.preferMedia(second.id(), media.id());
            service.updateProfile(first.id(), "Profilo A aggiornato",
                    Path.of("avatar.png"), "#AB12EF");

            firstProfileId = first.id();
            secondProfileId = second.id();
            authorId = author.id();
            sectionId = section.id();
            secondSectionId = secondSection.id();
            mediaId = media.id();
            unsectionedMediaId = unsectioned.id();
        }

        try (HibernateCatalogDatabase reopened = new HibernateCatalogDatabase(file)) {
            CatalogService service = service(reopened);
            CatalogProfile first = service.profiles().stream()
                    .filter(profile -> profile.id().equals(firstProfileId)).findFirst().orElseThrow();
            CatalogProfile second = service.profiles().stream()
                    .filter(profile -> profile.id().equals(secondProfileId)).findFirst().orElseThrow();
            CatalogMedia media = service.media().stream()
                    .filter(item -> item.id().equals(mediaId)).findFirst().orElseThrow();

            assertEquals(Set.of(mediaId), first.preferredMediaIds());
            assertEquals("Profilo A aggiornato", first.name());
            assertEquals(Path.of("avatar.png"), first.photoPath());
            assertEquals("#AB12EF", first.avatarColorHex());
            assertEquals(Set.of(authorId), first.preferredAuthorIds());
            assertEquals(Set.of(mediaId), second.preferredMediaIds());
            assertEquals(java.util.Optional.of(authorId), media.authorId());
            assertEquals(Set.of(sectionId, secondSectionId), media.sectionIds());
            assertEquals(Path.of("video/film.mp4"), media.filePath());
            assertEquals(Path.of("poster/film.png"), media.coverPath());
            assertEquals("Descrizione", service.authors().getFirst().description());
            assertEquals(1, service.mediaBySection(sectionId).size());
            assertEquals(1, service.mediaBySection(secondSectionId).size());
            CatalogMedia unsectioned = service.media().stream()
                    .filter(item -> item.id().equals(unsectionedMediaId)).findFirst().orElseThrow();
            assertTrue(unsectioned.sectionIds().isEmpty());
            assertTrue(unsectioned.authorId().isEmpty());
            assertEquals(1, service.mediaByAuthor(authorId).size());
        }
    }

    @Test
    @DisplayName("Il vincolo di unicità delle sezioni sopravvive alla riapertura")
    void nomeSezioneNormalizzatoUnivocoAncheDopoRiapertura() {
        Path file = temporaryDirectory.resolve("sezioni.db");
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            service(database).createSection(" Dramma");
        }

        try (HibernateCatalogDatabase reopened = new HibernateCatalogDatabase(file)) {
            CatalogService service = service(reopened);
            assertThrows(DuplicateCatalogSectionNameException.class,
                    () -> service.createSection("dramma   "));
            assertEquals(1, service.sections().size());
        }
    }

    @Test
    @DisplayName("Il database impedisce duplicati normalizzati anche fuori dal servizio")
    void vincoloUnicoDelDatabaseProteggeIlNomeDellaSezione() {
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(
                temporaryDirectory.resolve("vincolo-unico.db"))) {
            HibernateCatalogSectionRepository sections = new HibernateCatalogSectionRepository(database);
            sections.save(CatalogSection.create(" Dramma"));

            assertThrows(CatalogPersistenceException.class,
                    () -> sections.save(CatalogSection.create("dramma   ")));
        }
    }

    @Test
    @DisplayName("Il database rifiuta un media collegato a un autore inesistente")
    void chiaveEsternaAutoreDelMediaVieneApplicata() {
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(
                temporaryDirectory.resolve("chiave-esterna.db"))) {
            HibernateCatalogMediaRepository media = new HibernateCatalogMediaRepository(database);
            CatalogMedia invalid = CatalogMedia.create(Path.of("film.dat"), "Film", UUID.randomUUID());

            assertThrows(CatalogPersistenceException.class, () -> media.save(invalid));
            assertTrue(media.findAll().isEmpty());
        }
    }

    @Test
    @DisplayName("Cancellare un profilo persistente conserva il catalogo condiviso")
    void cancellazioneProfiloNonRimuoveMediaAutoriOSezioniPersistenti() {
        Path file = temporaryDirectory.resolve("cancellazione.db");
        UUID removedProfileId;
        UUID retainedProfileId;
        UUID authorId;
        UUID sectionId;
        UUID mediaId;
        try (HibernateCatalogDatabase database = new HibernateCatalogDatabase(file)) {
            CatalogService service = service(database);
            CatalogProfile removed = service.createProfile("Da cancellare");
            CatalogProfile retained = service.createProfile("Da mantenere");
            CatalogAuthor author = service.addAuthor(CatalogAuthor.create("Autore"));
            CatalogSection section = service.createSection("Sezione");
            CatalogMedia media = service.addMedia(new CatalogMedia(UUID.randomUUID(),
                    Path.of("film.dat"), "Film", null, null, author.id(), Set.of(section.id())));
            service.preferMedia(removed.id(), media.id());
            service.preferAuthor(retained.id(), author.id());
            removedProfileId = removed.id();
            retainedProfileId = retained.id();
            authorId = author.id();
            sectionId = section.id();
            mediaId = media.id();
            service.deleteProfile(removedProfileId);
        }

        try (HibernateCatalogDatabase reopened = new HibernateCatalogDatabase(file)) {
            CatalogService service = service(reopened);
            assertTrue(service.profiles().stream().noneMatch(p -> p.id().equals(removedProfileId)));
            CatalogProfile retained = service.profiles().stream()
                    .filter(p -> p.id().equals(retainedProfileId)).findFirst().orElseThrow();
            assertEquals(Set.of(authorId), retained.preferredAuthorIds());
            assertTrue(service.media().stream().anyMatch(m -> m.id().equals(mediaId)));
            assertEquals(1, service.authors().size());
            assertEquals(1, service.sections().size());
            assertEquals(1, service.mediaBySection(sectionId).size());
        }
    }

    private CatalogService service(HibernateCatalogDatabase database) {
        return new CatalogService(
                new HibernateCatalogProfileRepository(database),
                new HibernateCatalogMediaRepository(database),
                new HibernateCatalogSectionRepository(database),
                new HibernateCatalogAuthorRepository(database));
    }
}
