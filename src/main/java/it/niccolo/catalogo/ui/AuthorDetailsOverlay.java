package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.film.application.FilmCatalogController;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagLayout;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;

/** Details of a film author and a projection of that author's catalog associations. */
final class AuthorDetailsOverlay extends JPanel {
    AuthorDetailsOverlay(FilmCatalogController controller, UUID profileId, CatalogAuthor author,
                         Runnable close, Runnable editAction) {
        var details = controller.authorDetails(author.id());
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_MARGIN,
                UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_MARGIN));
        JPanel card = new RoundedCardPanel(UiMetrics.FILM_DETAILS_CORNER_RADIUS);
        int padding = UiMetrics.FILM_DETAILS_CARD_PADDING;
        card.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        card.setLayout(new BorderLayout(padding, UiMetrics.PAGE_PADDING));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        FlatButton back = new FlatButton("Indietro");
        back.setIcon(UiIcon.back());
        back.addActionListener(event -> close.run());
        header.add(back, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiMetrics.BUTTON_MARGIN, 0));
        actions.setOpaque(false);
        actions.add(FilmDetailsOverlay.favoriteButton("autore " + author.name(),
                controller.profile(profileId).preferredAuthorIds().contains(author.id()),
                selected -> controller.setAuthorFavorite(profileId, author.id(), selected)));
        FlatButton edit = new FlatButton("Modifica");
        edit.setIcon(UiIcon.edit());
        edit.addActionListener(event -> editAction.run());
        actions.add(edit);
        header.add(actions, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        JPanel portrait = new JPanel(new BorderLayout());
        portrait.setOpaque(false);
        JPanel photoSlot = new JPanel(new GridBagLayout());
        photoSlot.setOpaque(false);
        photoSlot.add(AuthorsGridPanel.authorAvatar(author, 210));
        portrait.add(photoSlot, BorderLayout.NORTH);
        card.add(portrait, BorderLayout.WEST);

        JPanel text = new FilmDetailsOverlay.DetailsTextPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(FilmDetailsOverlay.readableText(author.name(), 26, Font.BOLD));
        text.add(Box.createVerticalStrut(18));
        String description = author.description();
        text.add(FilmDetailsOverlay.readableText(description == null || description.isBlank()
                ? "Nessuna descrizione." : description, 17, Font.PLAIN));
        text.add(Box.createVerticalStrut(20));
        text.add(FilmDetailsOverlay.readableText("Film prodotti", 17, Font.BOLD));
        text.add(Box.createVerticalStrut(7));
        String titles = details.films().stream().map(CatalogMedia::title).collect(Collectors.joining("\n"));
        text.add(FilmDetailsOverlay.readableText(titles.isEmpty() ? "Nessun film associato." : titles, 16, Font.PLAIN));
        text.add(Box.createVerticalStrut(20));
        text.add(FilmDetailsOverlay.readableText("Generi", 17, Font.BOLD));
        text.add(Box.createVerticalStrut(7));
        String counts = details.genres().stream().map(count -> count.genre().name() + " (" + count.filmCount() + ")")
                .collect(Collectors.joining(", "));
        text.add(FilmDetailsOverlay.readableText(counts.isEmpty() ? "Nessun genere associato." : counts, 16, Font.PLAIN));
        card.add(FadeViewport.scrollPane(text, false, UiTheme.DUSK_BLUE, UiMetrics.CATALOG_VERTICAL_FADE), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
        CatalogDestinationPanel.installEscapeBack(this, close);
        UiKeyboardNavigation.install(this);
    }

    @Override protected void paintComponent(Graphics graphics) {
        graphics.setColor(new Color(0, 0, 0, 190));
        graphics.fillRect(0, 0, getWidth(), getHeight());
        super.paintComponent(graphics);
    }
}
