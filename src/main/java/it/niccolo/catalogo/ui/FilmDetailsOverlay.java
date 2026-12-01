package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.film.application.FilmCatalogController;
import it.niccolo.catalogo.framework.application.CatalogOverview;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.UUID;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;

/** Read-only film details and personal preferences. Editing belongs to the management flows. */
final class FilmDetailsOverlay extends JPanel {

    FilmDetailsOverlay(FilmCatalogController controller, UUID profileId, CatalogOverview.Entry entry, Runnable close) {
        CatalogProfile profile = controller.profile(profileId);
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_MARGIN,
                UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_MARGIN));
        JPanel card = new RoundedCardPanel(UiMetrics.FILM_DETAILS_CORNER_RADIUS);
        card.setLayout(new BorderLayout(UiMetrics.FILM_DETAILS_CARD_PADDING, UiMetrics.PAGE_PADDING));
        card.setBorder(BorderFactory.createEmptyBorder(UiMetrics.FILM_DETAILS_CARD_PADDING,
                UiMetrics.FILM_DETAILS_CARD_PADDING, UiMetrics.FILM_DETAILS_CARD_PADDING,
                UiMetrics.FILM_DETAILS_CARD_PADDING));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        FlatButton back = new FlatButton("Indietro");
        back.setIcon(UiIcon.back());
        back.addActionListener(event -> close.run());
        header.add(back, BorderLayout.WEST);
        JPanel actions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, UiMetrics.BUTTON_MARGIN, 0));
        actions.setOpaque(false);
        FlatButton heart = favoriteButton("film", profile.preferredMediaIds().contains(entry.media().id()),
                selected -> controller.setFilmFavorite(profileId, entry.media().id(), selected));
        actions.add(heart);
        FlatButton edit = new FlatButton("Modifica");
        edit.setIcon(UiIcon.edit());
        edit.setEnabled(false);
        edit.setToolTipText("La modifica sarà disponibile nella gestione dei film.");
        actions.add(edit);
        header.add(actions, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        JLabel poster = new JLabel(new PosterIcon(entry.media(), 252));
        JPanel posterArea = new JPanel(new GridBagLayout());
        posterArea.setOpaque(false);
        posterArea.add(poster, new GridBagConstraints(0, 0, 1, 1, 1, 0, GridBagConstraints.NORTH,
                GridBagConstraints.NONE, new Insets(0, 0, 0, 0), 0, 0));
        FlatButton play = FlatButton.circle(UiIcon.play());
        play.setEnabled(false);
        play.setToolTipText("La riproduzione sarà disponibile nella fase dedicata al player.");
        play.getAccessibleContext().setAccessibleName("Riproduci film");
        posterArea.add(play, new GridBagConstraints(0, 1, 1, 1, 1, 1, GridBagConstraints.NORTH,
                GridBagConstraints.NONE, new Insets(UiMetrics.BUTTON_MARGIN * 2, 0, 0, 0), 0, 0));
        card.add(posterArea, BorderLayout.WEST);

        JPanel text = new DetailsTextPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(readableText(entry.media().title(), 26, Font.BOLD));
        text.add(Box.createVerticalStrut(18));
        String description = entry.media().description();
        text.add(readableText(description == null || description.isBlank() ? "Nessuna descrizione." : description,
                17, Font.PLAIN));
        text.add(Box.createVerticalStrut(18));
        JPanel authorLine = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, UiMetrics.BUTTON_MARGIN, 0));
        authorLine.setOpaque(false);
        authorLine.setAlignmentX(LEFT_ALIGNMENT);
        JLabel authorName = new JLabel("Autore: " + entry.author().map(a -> a.name()).orElse("Non assegnato"));
        authorName.setFont(UiTheme.font(17, Font.BOLD));
        authorName.setForeground(UiTheme.HONEYDEW);
        authorLine.add(authorName);
        entry.author().ifPresent(author -> authorLine.add(favoriteButton("autore",
                profile.preferredAuthorIds().contains(author.id()),
                selected -> controller.setAuthorFavorite(profileId, author.id(), selected))));
        authorLine.setMaximumSize(new Dimension(Integer.MAX_VALUE, authorLine.getPreferredSize().height));
        text.add(authorLine);
        text.add(Box.createVerticalStrut(12));
        String genres = String.join(", ", entry.sections().stream().map(s -> s.name()).toList());
        text.add(readableText("Generi: " + (genres.isEmpty() ? "Nessuno" : genres), 16, Font.PLAIN));
        text.add(Box.createVerticalGlue());
        JScrollPane scroll = new JScrollPane(text, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
        CatalogDestinationPanel.installEscapeBack(this, close);
        UiKeyboardNavigation.install(this);
    }

    /** A heart changes only after the requested preference has been saved. */
    static FlatButton favoriteButton(String entity, boolean favorite, java.util.function.Consumer<Boolean> save) {
        FlatButton button = FlatButton.circle(UiIcon.heart(favorite));
        updateHeart(button, entity, favorite);
        button.addActionListener(event -> {
            boolean next = !button.isSelected();
            try {
                save.accept(next);
                updateHeart(button, entity, next);
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(button, exception.getMessage(), "Impossibile salvare la preferenza",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
        return button;
    }

    private static void updateHeart(FlatButton button, String entity, boolean favorite) {
        button.setSelected(favorite);
        button.setIcon(UiIcon.heart(favorite));
        String action = (favorite ? "Rimuovi " : "Aggiungi ") + entity + (favorite ? " dai preferiti" : " ai preferiti");
        button.setToolTipText(action);
        button.getAccessibleContext().setAccessibleName(action);
    }

    private static JTextArea readableText(String value, int size, int style) {
        JTextArea text = new JTextArea(value) {
            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setFocusable(false);
        text.setOpaque(false);
        text.setForeground(UiTheme.HONEYDEW);
        text.setFont(UiTheme.font(size, style));
        text.setAlignmentX(LEFT_ALIGNMENT);
        return text;
    }

    private static final class DetailsTextPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(600, 400); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(20, visible.height - 20);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    @Override protected void paintComponent(Graphics graphics) {
        graphics.setColor(new Color(0, 0, 0, 190));
        graphics.fillRect(0, 0, getWidth(), getHeight());
        super.paintComponent(graphics);
    }
}
