package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.film.application.FilmCatalogController;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/** Navigable, read-only shells for catalog forms not yet implemented. */
final class CatalogDestinationPanel extends JPanel {
    enum Page { FILM, AUTHOR, SECTION }

    CatalogDestinationPanel(Page page, Runnable back) {
        setLayout(new BorderLayout(UiMetrics.PAGE_PADDING, UiMetrics.PAGE_PADDING));
        setBackground(UiTheme.SPACE_INDIGO);
        setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN,
                UiMetrics.PAGE_PADDING, UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_PADDING));

        FlatButton backButton = new FlatButton("Indietro");
        backButton.setIcon(UiIcon.back());
        backButton.addActionListener(event -> back.run());
        installEscapeBack(this, back);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(backButton, BorderLayout.WEST);
        JLabel title = new JLabel(title(page), SwingConstants.CENTER);
        title.setForeground(UiTheme.HONEYDEW);
        title.setFont(UiTheme.font(24, Font.PLAIN));
        top.add(title, BorderLayout.CENTER);
        top.add(javax.swing.Box.createRigidArea(new Dimension(backButton.getPreferredSize().width, 0)), BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        String[] rows = fields(page);
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        for (int i = 0; i < rows.length; i++) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = i;
            c.anchor = GridBagConstraints.WEST;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.weightx = 0;
            c.insets = new Insets(8, 10, 8, 8);
            JLabel label = new JLabel(rows[i]);
            label.setForeground(UiTheme.HONEYDEW);
            label.setFont(UiTheme.font(15, Font.PLAIN));
            fields.add(label, c);

            c.gridx = 1;
            c.weightx = 1;
            c.insets = new Insets(8, 8, 8, 10);
            boolean description = rows[i].startsWith("Descrizione");
            JLabel box = new JLabel(" ");
            box.setOpaque(true);
            box.setBackground(UiTheme.DUSK_BLUE);
            box.setBorder(new UiRoundedBorder(UiTheme.HONEYDEW, 1,
                    UiMetrics.FORM_FIELD_CORNER_RADIUS, UiMetrics.BUTTON_PADDING_VERTICAL,
                    UiMetrics.BUTTON_PADDING_HORIZONTAL));
            box.setPreferredSize(new Dimension(500, description
                    ? UiMetrics.DESCRIPTION_FIELD_HEIGHT : 42));
            fields.add(box, c);
        }
        JPanel paper = new JPanel(new GridBagLayout());
        paper.setOpaque(false);
        paper.setPreferredSize(new Dimension(900, 500));
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.gridy = 0;
        left.weightx = 0.7;
        left.weighty = 0;
        left.fill = GridBagConstraints.HORIZONTAL;
        left.anchor = GridBagConstraints.NORTHWEST;
        left.insets = new Insets(0, 0, 0, 18);
        paper.add(fields, left);
        if (page != Page.SECTION) {
            GridBagConstraints right = new GridBagConstraints();
            right.gridx = 1;
            right.gridy = 0;
            right.weightx = 0.3;
            right.weighty = 1;
            right.fill = GridBagConstraints.NONE;
            right.anchor = GridBagConstraints.NORTH;
            paper.add(imagePanel(page), right);
        }
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(paper);
        add(center, BorderLayout.CENTER);

        JLabel note = new JLabel("Scheda di destinazione pronta per la fase di inserimento.", SwingConstants.CENTER);
        note.setForeground(UiTheme.HONEYDEW);
        note.setFont(UiTheme.font(13, Font.PLAIN));
        add(note, BorderLayout.SOUTH);
        UiKeyboardNavigation.install(this);
    }

    private static String title(Page page) {
        return switch (page) {
            case FILM -> "Aggiungi film (media)";
            case AUTHOR -> "Aggiungi autore (contributore)";
            case SECTION -> "Aggiungi genere (sezione)";
        };
    }

    private static String[] fields(Page page) {
        return switch (page) {
            case FILM -> new String[] {"Titolo (obbligatorio)", "File video (obbligatorio)",
                    "Descrizione (facoltativa)", "Autore (facoltativo)", "Generi (facoltativi)"};
            case AUTHOR -> new String[] {"Nome (obbligatorio)", "Descrizione (facoltativa)"};
            case SECTION -> new String[] {"Nome del genere (obbligatorio)"};
        };
    }

    private static JPanel imagePanel(Page page) {
        JPanel imagePanel = new JPanel();
        imagePanel.setOpaque(false);
        imagePanel.setLayout(new javax.swing.BoxLayout(imagePanel, javax.swing.BoxLayout.Y_AXIS));
        JLabel label = new JLabel(page == Page.FILM ? "Locandina (facoltativa)" : "Foto facoltativa");
        label.setForeground(UiTheme.HONEYDEW);
        label.setFont(UiTheme.font(15, Font.PLAIN));
        label.setAlignmentX(CENTER_ALIGNMENT);
        imagePanel.add(label);
        imagePanel.add(javax.swing.Box.createVerticalStrut(12));
        if (page == Page.FILM) {
            PosterPlaceholder poster = new PosterPlaceholder();
            poster.setAlignmentX(CENTER_ALIGNMENT);
            imagePanel.add(poster);
        } else {
            AvatarView avatar = new AvatarView("A", UiTheme.DUSK_BLUE, null, 150);
            avatar.setAlignmentX(CENTER_ALIGNMENT);
            imagePanel.add(avatar);
        }
        return imagePanel;
    }

    static void installEscapeBack(JPanel panel, Runnable back) {
        panel.getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(javax.swing.KeyStroke.getKeyStroke("ESCAPE"), "back");
        panel.getActionMap().put("back", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) { back.run(); }
        });
    }
}

/** Portrait 3:4 placeholder used by the film destination scaffold. */
final class PosterPlaceholder extends JPanel {
    PosterPlaceholder() {
        setOpaque(false);
        setPreferredSize(new Dimension(UiMetrics.CATALOG_CARD_WIDTH, UiMetrics.CATALOG_CARD_HEIGHT));
        setMinimumSize(getPreferredSize());
        setBorder(new UiRoundedBorder(UiTheme.HONEYDEW, 1,
                UiMetrics.CATALOG_CARD_CORNER_RADIUS, UiMetrics.CARD_PADDING_VERTICAL,
                UiMetrics.CARD_PADDING_HORIZONTAL));
    }

    @Override protected void paintComponent(java.awt.Graphics graphics) {
        super.paintComponent(graphics);
        java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        int diameter = UiMetrics.CATALOG_CARD_CORNER_RADIUS * 2;
        g.setColor(UiTheme.DUSK_BLUE);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
        g.setColor(UiTheme.HONEYDEW);
        String text = "Anteprima\nlocandina";
        java.awt.FontMetrics metrics = g.getFontMetrics(UiTheme.font(14, Font.PLAIN));
        g.setFont(UiTheme.font(14, Font.PLAIN));
        String[] lines = text.split("\\n");
        int y = (getHeight() - lines.length * metrics.getHeight()) / 2 + metrics.getAscent();
        for (String line : lines) {
            int x = (getWidth() - metrics.stringWidth(line)) / 2;
            g.drawString(line, x, y);
            y += metrics.getHeight();
        }
        g.dispose();
    }
}

/** Four-column author overview reachable from the catalog navigation shell. */
final class AuthorsGridPanel extends JPanel {
    private final java.util.Map<UUID, FlatButton> hearts = new java.util.HashMap<>();

    AuthorsGridPanel(FilmCatalogController controller, UUID profileId, Runnable back,
                     java.util.function.Consumer<CatalogAuthor> editAction,
                     java.util.function.BiConsumer<CatalogAuthor, RoundedCardButton> detailsAction) {
        setLayout(new BorderLayout(UiMetrics.PAGE_PADDING, UiMetrics.PAGE_PADDING));
        setBackground(UiTheme.SPACE_INDIGO);
        setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN,
                UiMetrics.PAGE_PADDING, UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_PADDING));

        FlatButton backButton = new FlatButton("Indietro");
        backButton.setIcon(UiIcon.back());
        backButton.addActionListener(event -> back.run());
        CatalogDestinationPanel.installEscapeBack(this, back);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(backButton, BorderLayout.WEST);
        JLabel title = new JLabel("Autori", SwingConstants.CENTER);
        title.setForeground(UiTheme.HONEYDEW);
        title.setFont(UiTheme.font(24, Font.PLAIN));
        top.add(title, BorderLayout.CENTER);
        top.add(javax.swing.Box.createRigidArea(new Dimension(backButton.getPreferredSize().width, 0)), BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        List<CatalogAuthor> authors = controller.authors();
        var favorites = controller.profile(profileId).preferredAuthorIds();
        if (authors.isEmpty()) {
            JLabel empty = new JLabel("Non ci sono ancora autori nel catalogo.", SwingConstants.CENTER);
            empty.setForeground(UiTheme.HONEYDEW);
            empty.setFont(UiTheme.font(16, Font.PLAIN));
            add(empty, BorderLayout.CENTER);
        } else {
            JPanel grid = new JPanel(new GridBagLayout());
            grid.setOpaque(false);
            for (int i = 0; i < authors.size(); i++) {
                GridBagConstraints c = new GridBagConstraints();
                c.gridx = i % 4;
                c.gridy = i / 4;
                c.insets = new Insets(UiMetrics.BUTTON_MARGIN, UiMetrics.BUTTON_MARGIN,
                        UiMetrics.BUTTON_MARGIN, UiMetrics.BUTTON_MARGIN);
                c.anchor = GridBagConstraints.NORTHWEST;
                CatalogAuthor author = authors.get(i);
                grid.add(authorCard(author, favorites.contains(author.id()), selected ->
                        controller.setAuthorFavorite(profileId, author.id(), selected),
                        () -> editAction.accept(author), detailsAction), c);
            }
            JScrollPane scroll = FadeViewport.scrollPane(grid, false, UiTheme.SPACE_INDIGO, UiMetrics.CATALOG_VERTICAL_FADE);
            add(scroll, BorderLayout.CENTER);
        }
        UiKeyboardNavigation.install(this);
    }

    void refreshFavorite(CatalogAuthor author, boolean selected) {
        FilmDetailsOverlay.updateHeart(hearts.get(author.id()), "autore " + author.name(), selected);
    }

    private RoundedCardButton authorCard(CatalogAuthor author, boolean favorite,
                                         java.util.function.Consumer<Boolean> saveFavorite, Runnable editAction,
                                         java.util.function.BiConsumer<CatalogAuthor, RoundedCardButton> detailsAction) {
        RoundedCardButton card = new RoundedCardButton();
        card.setBackground(UiTheme.DUSK_BLUE);
        card.setPreferredSize(new Dimension(UiMetrics.CATALOG_CARD_WIDTH, UiMetrics.CATALOG_CARD_HEIGHT));
        card.setMinimumSize(new Dimension(UiMetrics.CATALOG_CARD_WIDTH, UiMetrics.CATALOG_CARD_HEIGHT));
        card.setLayout(new BorderLayout());
        card.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        card.getAccessibleContext().setAccessibleName("Dettagli autore " + author.name());
        card.addActionListener(event -> detailsAction.accept(author, card));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        FlatButton heart = FilmDetailsOverlay.favoriteButton("autore " + author.name(), favorite, saveFavorite);
        hearts.put(author.id(), heart);
        top.add(heart, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);
        AvatarView avatar = authorAvatar(author, 100);
        avatar.setAlignmentX(CENTER_ALIGNMENT);
        JLabel name = new JLabel(author.name(), SwingConstants.CENTER);
        name.setForeground(UiTheme.HONEYDEW);
        name.setFont(UiTheme.font(15, Font.PLAIN));
        name.setAlignmentX(CENTER_ALIGNMENT);
        JPanel portrait = new JPanel(new GridBagLayout());
        portrait.setOpaque(false);
        portrait.add(avatar);
        card.add(portrait, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        name.setToolTipText(author.name());
        bottom.add(name, BorderLayout.CENTER);
        FlatButton edit = FlatButton.circle(UiIcon.edit());
        edit.setToolTipText("Modifica " + author.name());
        edit.getAccessibleContext().setAccessibleName(edit.getToolTipText());
        edit.addActionListener(event -> editAction.run());
        bottom.add(edit, BorderLayout.EAST);
        card.add(bottom, BorderLayout.SOUTH);
        ProfileChooserPanel.forwardMouseClick(name, card);
        return card;
    }

    static AvatarView authorAvatar(CatalogAuthor author, int size) {
        return new AvatarView(firstInitial(author.name()),
                UiTheme.colorFromHex(author.avatarColorHex(),
                        UiTheme.colorFromHex(UiTheme.fallbackAvatarColor(author.id().toString()), UiTheme.DUSK_BLUE)),
                author.photoPath(), size);
    }

    private static String firstInitial(String name) {
        return name == null || name.isBlank() ? "?" : name.trim().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
    }

}
