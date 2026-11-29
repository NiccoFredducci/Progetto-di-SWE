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
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HibernateCatalogPersistenceTest {
    @TempDir
    Path temporaryDirectory;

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
            CatalogProfile first = service.createProfile("Profilo A");
            CatalogProfile second = service.createProfile("Profilo B");
            CatalogAuthor author = service.addAuthor(new CatalogAuthor(UUID.randomUUID(), "Autore",
                    Path.of("artisti/autore.png"), "Descrizione"));
            CatalogSection section = service.createSection("Dramma");
            CatalogSection secondSection = service.createSection("Classici");
            CatalogMedia media = service.addMedia(new CatalogMedia(UUID.randomUUID(),
                    Path.of("video/film.mp4"), "Film", "Trama", Path.of("poster/film.png"),
                    author.id(), Set.of(section.id(), secondSection.id())));
            CatalogMedia unsectioned = service.addMedia(
                    CatalogMedia.create(Path.of("video/altro.mp4"), "Altro", author.id()));
            service.preferMedia(first.id(), media.id());
            service.preferAuthor(first.id(), author.id());
            service.preferMedia(second.id(), media.id());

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
            assertEquals(Set.of(authorId), first.preferredAuthorIds());
            assertEquals(Set.of(mediaId), second.preferredMediaIds());
            assertEquals(authorId, media.authorId());
            assertEquals(Set.of(sectionId, secondSectionId), media.sectionIds());
            assertEquals(Path.of("video/film.mp4"), media.filePath());
            assertEquals(Path.of("poster/film.png"), media.coverPath());
            assertEquals("Descrizione", service.authors().getFirst().description());
            assertEquals(1, service.mediaBySection(sectionId).size());
            assertEquals(1, service.mediaBySection(secondSectionId).size());
            CatalogMedia unsectioned = service.media().stream()
                    .filter(item -> item.id().equals(unsectionedMediaId)).findFirst().orElseThrow();
            assertTrue(unsectioned.sectionIds().isEmpty());
            assertEquals(2, service.mediaByAuthor(authorId).size());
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
