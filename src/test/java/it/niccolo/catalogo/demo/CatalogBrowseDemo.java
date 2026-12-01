package it.niccolo.catalogo.demo;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import it.niccolo.catalogo.framework.persistence.hibernate.*;
import it.niccolo.catalogo.ui.CatalogApplicationWindow;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Test-only launcher: never reads or modifies the real catalog database. */
public final class CatalogBrowseDemo {
    private CatalogBrowseDemo() { }

    public static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Path target = Files.createDirectories(Path.of("target"));
        Path directory = Files.createTempDirectory(target, "catalog-demo-");
        try (var input = CatalogBrowseDemo.class.getResourceAsStream("/demo/film-demo.mp4")) {
            if (input == null) throw new IllegalStateException("Video demo assente");
            Files.copy(input, directory.resolve("video-dimostrativo.mp4"));
        }
        Path cover = directory.resolve("locandina-orizzontale.png");
        BufferedImage image = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.ORANGE); g.fillRect(0, 0, 180, 300);
        g.setColor(Color.BLUE); g.fillRect(180, 0, 240, 300);
        g.setColor(Color.GREEN); g.fillRect(420, 0, 180, 300);
        g.setColor(Color.WHITE); g.fillOval(260, 110, 80, 80);
        g.dispose();
        ImageIO.write(image, "png", cover.toFile());

        HibernateCatalogDatabase database = new HibernateCatalogDatabase(directory.resolve("catalogo.db"));
        try {
            var catalog = new CatalogService(new HibernateCatalogProfileRepository(database),
                    new HibernateCatalogMediaRepository(database), new HibernateCatalogSectionRepository(database),
                    new HibernateCatalogAuthorRepository(database));
            var ada = catalog.createProfile("Ada");
            catalog.createProfile("Bruno");
            UUID drama = catalog.createSection("Dramma").id();
            UUID science = catalog.createSection("Fantascienza").id();
            UUID adventure = catalog.createSection("Avventura").id();
            catalog.createSection("Animazione");
            catalog.createSection("Western");
            UUID sole = catalog.addAuthor(CatalogAuthor.create("Sole Rossi")).id();
            UUID luna = catalog.addAuthor(new CatalogAuthor(UUID.randomUUID(), "Luna Bianchi", cover,
                    "Autrice dimostrativa")).id();
            catalog.addAuthor(CatalogAuthor.create("Autore senza film"));
            catalog.addAuthor(CatalogAuthor.create("Carlo Verde"));
            catalog.addAuthor(CatalogAuthor.create("Marta Neri"));
            var favorite = film(catalog, directory, "Zeta sole", "Ultima avventura", cover, sole, drama, adventure);
            film(catalog, directory, "Asole", "Esempio di corrispondenza nel titolo", null, null, drama, science);
            film(catalog, directory, "Alba", "Il sole sorge sul mare", null, luna, drama);
            film(catalog, directory, "Brina", "Una storia d'inverno", null, sole, drama);
            film(catalog, directory, "Cielo", null, null, sole, drama);
            film(catalog, directory, "Caffè", null, null, null, drama);
            film(catalog, directory, "Caffe", null, null, null, drama);
            film(catalog, directory, "Una storia con un titolo molto lungo che scorre nella riga", null, null, luna, drama);
            film(catalog, directory, "Sole isolato", null, null, null);
            catalog.preferMedia(ada.id(), favorite.id());
            catalog.preferAuthor(ada.id(), sole);
            SwingUtilities.invokeLater(() -> { DemoCapture.install(); new CatalogApplicationWindow(catalog, database::close).setVisible(true); });
        } catch (Exception exception) {
            database.close();
            throw exception;
        }
    }

    private static CatalogMedia film(CatalogService catalog, Path directory, String title, String description,
                                     Path cover, UUID author, UUID... sections) {
        // The selected sample is playable; the others exercise missing-file feedback.
        return catalog.addMedia(new CatalogMedia(UUID.randomUUID(), directory.resolve(title.equals("Zeta sole") ? "video-dimostrativo.mp4" : "video-assente.mp4"),
                title, description, cover, author, Set.of(sections)));
    }
}
