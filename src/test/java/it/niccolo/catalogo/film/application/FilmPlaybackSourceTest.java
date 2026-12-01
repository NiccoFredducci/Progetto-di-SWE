package it.niccolo.catalogo.film.application;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class FilmPlaybackSourceTest {
    @TempDir Path temp;
    @Test void percorsoLocaleConSpaziEAccenti() throws Exception {
        Path file = Files.createFile(temp.resolve("Un film è qui.MP4"));
        assertEquals(file.toUri(), FilmPlaybackSource.resolve(file));
    }
    @Test void percorsoInesistenteODirectoryRifiutati() {
        assertThrows(IllegalArgumentException.class, () -> FilmPlaybackSource.resolve(temp.resolve("manca.mp4")));
        assertThrows(IllegalArgumentException.class, () -> FilmPlaybackSource.resolve(temp));
        assertThrows(IllegalArgumentException.class, () -> FilmPlaybackSource.resolve(null));
    }
    @Test void formatoNonSupportatoRifiutato() throws Exception {
        Path file = Files.createFile(temp.resolve("video.mkv"));
        assertThrows(IllegalArgumentException.class, () -> FilmPlaybackSource.resolve(file));
        assertEquals(Files.createFile(temp.resolve("video.m4v")).toUri(), FilmPlaybackSource.resolve(temp.resolve("video.m4v")));
    }
}
