package it.niccolo.catalogo.film.application;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/** Local playback policy of the film specialization, not a catalog invariant. */
public final class FilmPlaybackSource {
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of("mp4", "m4v");
    private FilmPlaybackSource() { }

    public static URI resolve(Path path) {
        if (path == null || !Files.isRegularFile(path) || !Files.isReadable(path)) {
            throw new IllegalArgumentException("Il video non esiste o non è accessibile. Controlla il percorso nella scheda di modifica.");
        }
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || !SUPPORTED_EXTENSIONS.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Il player integrato supporta video MP4/M4V (H.264/AAC). Seleziona un video compatibile.");
        }
        return path.toAbsolutePath().normalize().toUri();
    }
}
