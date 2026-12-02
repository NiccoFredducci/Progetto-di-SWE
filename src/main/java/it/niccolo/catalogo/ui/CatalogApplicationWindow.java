package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.application.CatalogOverview;
import it.niccolo.catalogo.film.application.FilmCatalogController;
import it.niccolo.catalogo.framework.domain.CatalogAuthor;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import javax.swing.JPanel;


import javax.swing.WindowConstants;

/** Window coordinating profile management and the film catalog views. */
public final class CatalogApplicationWindow extends JFrame {
    private static final String CHOOSER = "chooser";
    private static final String EDITOR = "editor";
    private static final String CATALOG = "catalog";
    private static final String DESTINATION = "destination";
    private static final String AUTHORS = "authors";

    private final CatalogService catalog;
    private final FilmCatalogController films;
    private final JPanel pages = new JPanel(new java.awt.CardLayout());
    private CatalogProfile activeProfile;
    private CatalogRowsPanel rows;
    private boolean borderless = true;
    private Rectangle windowedBounds;
    private int windowedState = NORMAL;

    public CatalogApplicationWindow(CatalogService catalog, Runnable onClose) {
        super("Catalogo multimediale");
        this.catalog = Objects.requireNonNull(catalog);
        films = new FilmCatalogController(catalog);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(960, 650));
        setSize(1200, 800);
        setLocationRelativeTo(null);
        windowedBounds = getBounds();
        setUndecorated(true);
        setBounds(getGraphicsConfiguration().getBounds());
        getRootPane().registerKeyboardAction(event -> toggleBorderless(), KeyStroke.getKeyStroke("F11"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getContentPane().setBackground(UiTheme.SPACE_INDIGO);
        setContentPane(pages);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) {
                FilmPlayerDialog.shutdownRuntime();
                dispose();
                onClose.run();
            }
        });
        showChooser();
    }

    private void toggleBorderless() {
        Rectangle monitorBounds = getGraphicsConfiguration().getBounds();
        Component focused = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        if (!borderless) {
            windowedState = getExtendedState();
            if ((windowedState & MAXIMIZED_BOTH) == 0) windowedBounds = getBounds();
        }
        // Swing changes native decorations only while the frame has no native peer.
        dispose();
        borderless = !borderless;
        setUndecorated(borderless);
        setExtendedState(NORMAL);
        setBounds(borderless ? monitorBounds : windowedBounds);
        if (!borderless) setExtendedState(windowedState);
        setVisible(true);
        if (focused != null && SwingUtilities.isDescendingFrom(focused, this)) {
            SwingUtilities.invokeLater(focused::requestFocusInWindow);
        }
    }

    private void showChooser() {
        pages.removeAll();
        pages.add(new ProfileChooserPanel(catalog, ignored -> showEditor(null), this::openCatalog), CHOOSER);
        showCard(CHOOSER);
    }

    private void showEditor(CatalogProfile profile) {
        ProfileEditorPanel editor = new ProfileEditorPanel(catalog, profile,
                saved -> {
                    if (profile == null) {
                        showChooser();
                    } else {
                        activeProfile = saved;
                        showCatalog();
                    }
                }, () -> {
                    if (profile == null) {
                        showChooser();
                    } else {
                        activeProfile = profile;
                        showCatalog();
                    }
                }, () -> {
                    activeProfile = null;
                    showChooser();
                });
        pages.removeAll();
        pages.add(editor, EDITOR);
        showCard(EDITOR);
    }

    private void openCatalog(CatalogProfile profile) {
        activeProfile = profile;
        showCatalog();
    }

    private void showCatalog() {
        activeProfile = films.profile(activeProfile.id());
        pages.removeAll();
        pages.add(buildCatalogShell(), CATALOG);
        showCard(CATALOG);
    }

    private JPanel buildCatalogShell() {
        JPanel screen = new JPanel(new BorderLayout(0, Math.max(0, UiMetrics.PAGE_PADDING - UiMetrics.CATALOG_VERTICAL_FADE)));
        screen.setBackground(UiTheme.SPACE_INDIGO);
        screen.setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN,
                0, UiMetrics.PAGE_MARGIN, 0));

        JPanel header = new JPanel(new BorderLayout(24, 0));
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, UiMetrics.PAGE_PADDING, 0, UiMetrics.PAGE_PADDING));
        int menuSize = UiMetrics.CATALOG_MENU_SIZE;
        AvatarView avatar = new AvatarView(activeProfile.name().substring(0, 1).toUpperCase(java.util.Locale.ROOT),
                UiTheme.colorFromHex(activeProfile.avatarColorHex(),
                        UiTheme.colorFromHex(UiTheme.fallbackAvatarColor(activeProfile.id().toString()), UiTheme.DUSK_BLUE)),
                activeProfile.photoPath(), menuSize - 6);
        avatar.setSize(avatar.getPreferredSize());
        javax.swing.Icon avatarIcon = new javax.swing.Icon() {
            public int getIconWidth() { return avatar.getWidth(); }
            public int getIconHeight() { return avatar.getHeight(); }
            public void paintIcon(java.awt.Component component, java.awt.Graphics graphics, int x, int y) {
                java.awt.Graphics g = graphics.create(x, y, getIconWidth(), getIconHeight());
                avatar.paint(g); g.dispose();
            }
        };
        FlatButton profileButton = FlatButton.circle(avatarIcon, menuSize);
        profileButton.setToolTipText("Profilo: " + activeProfile.name());
        profileButton.getAccessibleContext().setAccessibleName(profileButton.getToolTipText());
        profileButton.addActionListener(event -> showProfileMenu(profileButton));
        JPanel profileSlot = new JPanel(new java.awt.GridBagLayout());
        profileSlot.setOpaque(false);
        profileSlot.add(profileButton);
        header.add(profileSlot, BorderLayout.WEST);

        rows = new CatalogRowsPanel(films, activeProfile.id(), (entry, opener) -> showFilmDetails(screen, entry, opener));
        SearchBar search = new SearchBar("Cerca film", query -> {
            rows.search(query);
            UiKeyboardNavigation.refreshControls(screen);
        });
        header.add(search, BorderLayout.CENTER);

        FlatButton actions = FlatButton.circle(UiIcon.clapper(), menuSize); actions.setToolTipText("Aggiungi contenuto");
        actions.getAccessibleContext().setAccessibleName("Azioni catalogo");
        actions.addActionListener(event -> showCatalogActions(actions, screen));
        header.add(actions, BorderLayout.EAST);
        screen.add(header, BorderLayout.NORTH);

        CatalogRowsPanel contentRows = rows;
        screen.add(contentRows, BorderLayout.CENTER);
        screen.addMouseWheelListener(contentRows::scrollVertical);

        FlatButton authors = new FlatButton("Autori");
        authors.setIcon(UiIcon.authors());
        authors.addActionListener(event -> showAuthors());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(0, UiMetrics.PAGE_PADDING, 0, UiMetrics.PAGE_PADDING));
        footer.add(authors, BorderLayout.EAST);
        screen.add(footer, BorderLayout.SOUTH);
        UiKeyboardNavigation.install(screen);
        return screen;
    }

    private void showProfileMenu(FlatButton anchor) {
        PillActionMenu menu = new PillActionMenu(anchor);
        menu.addAction(UiIcon.settings(), "Impostazioni profilo", () -> showEditor(activeProfile));
        menu.addAction(UiIcon.exit(), "Esci dal profilo", () -> { activeProfile = null; showChooser(); });
        menu.open(anchor);
    }

    private void showCatalogActions(FlatButton anchor, JPanel screen) {
        PillActionMenu menu = new PillActionMenu(anchor);
        menu.addAction(UiIcon.play(), "Aggiungi film", () -> showDestination(CatalogDestinationPanel.Page.FILM));
        menu.addAction(UiIcon.authors(), "Aggiungi autore", () -> showDestination(CatalogDestinationPanel.Page.AUTHOR));
        menu.addAction(UiIcon.genre(), "Aggiungi genere", () -> showSectionOverlay(screen, anchor));
        menu.open(anchor);
    }

    private void showDestination(CatalogDestinationPanel.Page page) {
        pages.removeAll();
        pages.add(new ContentEditorPanel(catalog, page == CatalogDestinationPanel.Page.FILM, null, null, this::showCatalog), DESTINATION);
        showCard(DESTINATION);
    }

    private void showSectionOverlay(JPanel screen, FlatButton anchor) {
        javax.swing.JRootPane root = getRootPane();
        java.awt.Component previousGlassPane = root.getGlassPane();
        SectionCreationOverlay overlay = new SectionCreationOverlay(catalog, () -> {
            javax.swing.JComponent dismissed = (javax.swing.JComponent) root.getGlassPane();
            dismissed.setVisible(false);
            rows.reload();
            UiKeyboardNavigation.refreshControls(screen);
            UiKeyboardNavigation.resumeAfterOverlay(screen, anchor, dismissed);
            root.setGlassPane(previousGlassPane);
            pages.revalidate();
            pages.repaint();
        });
        root.setGlassPane(overlay);
        overlay.setVisible(true);
        overlay.revalidate();
        overlay.repaint();
    }

    private void showFilmDetails(JPanel screen, CatalogOverview.Entry entry, RoundedCardButton opener) {
        javax.swing.JRootPane root = getRootPane();
        java.awt.Component previous = root.getGlassPane();
        CatalogProfile original = films.profile(activeProfile.id());
        FilmDetailsOverlay overlay = new FilmDetailsOverlay(films, activeProfile.id(), entry, () -> {
            javax.swing.JComponent dismissed = (javax.swing.JComponent) root.getGlassPane();
            dismissed.setVisible(false);
            activeProfile = films.profile(activeProfile.id());
            javax.swing.JComponent restored = opener;
            if (!original.preferredMediaIds().equals(activeProfile.preferredMediaIds())
                    || !original.preferredAuthorIds().equals(activeProfile.preferredAuthorIds())) {
                rows.reload();
                UiKeyboardNavigation.refreshControls(screen);
                restored = rows.replacementFor(opener, entry.media().id());
                if (restored == null) restored = (javax.swing.JComponent) screen.getFocusTraversalPolicy().getDefaultComponent(screen);
            }
            UiKeyboardNavigation.resumeAfterOverlay(screen, restored, dismissed);
            root.setGlassPane(previous);
            screen.revalidate();
            screen.repaint();
        }, () -> {
            root.getGlassPane().setVisible(false);
            root.setGlassPane(previous);
            pages.removeAll();
            pages.add(new ContentEditorPanel(catalog, true, entry.media(), null, this::showCatalog), DESTINATION);
            showCard(DESTINATION);
        });
        root.setGlassPane(overlay);
        overlay.setVisible(true);
        overlay.revalidate();
        overlay.repaint();
        java.awt.Component initial = overlay.getFocusTraversalPolicy().getDefaultComponent(overlay);
        javax.swing.SwingUtilities.invokeLater(initial::requestFocusInWindow);
    }

    private void showAuthors() {
        pages.removeAll();
        pages.add(new AuthorsGridPanel(films, activeProfile.id(), this::showCatalog, this::showAuthorEditor,
                this::showAuthorDetails), AUTHORS);
        showCard(AUTHORS);
    }

    private void showAuthorEditor(CatalogAuthor author) {
        pages.removeAll();
        pages.add(new ContentEditorPanel(catalog, false, null, author, this::showAuthors), DESTINATION);
        showCard(DESTINATION);
    }

    private void showAuthorDetails(CatalogAuthor author, RoundedCardButton opener) {
        var root = getRootPane();
        var previous = root.getGlassPane();
        var grid = (AuthorsGridPanel) javax.swing.SwingUtilities.getAncestorOfClass(AuthorsGridPanel.class, opener);
        AuthorDetailsOverlay overlay = new AuthorDetailsOverlay(films, activeProfile.id(), author, () -> {
            var dismissed = (javax.swing.JComponent) root.getGlassPane();
            dismissed.setVisible(false);
            root.setGlassPane(previous);
            activeProfile = films.profile(activeProfile.id());
            grid.refreshFavorite(author, activeProfile.preferredAuthorIds().contains(author.id()));
            UiKeyboardNavigation.resumeAfterOverlay(grid, opener, dismissed);
            grid.repaint();
        }, () -> {
            root.getGlassPane().setVisible(false);
            root.setGlassPane(previous);
            showAuthorEditor(author);
        });
        root.setGlassPane(overlay);
        overlay.setVisible(true);
        var first = overlay.getFocusTraversalPolicy().getDefaultComponent(overlay);
        if (first != null) javax.swing.SwingUtilities.invokeLater(first::requestFocusInWindow);
    }

    private void showCard(String name) {
        ((java.awt.CardLayout) pages.getLayout()).show(pages, name);
        pages.revalidate();
        pages.repaint();
        for (java.awt.Component component : pages.getComponents()) {
            if (!component.isVisible() || !(component instanceof javax.swing.JComponent screen)
                    || !screen.isFocusCycleRoot()) continue;
            javax.swing.SwingUtilities.invokeLater(() -> {
                java.awt.FocusTraversalPolicy policy = screen.getFocusTraversalPolicy();
                if (policy != null) {
                    java.awt.Component initial = policy.getDefaultComponent(screen);
                    if (initial != null) initial.requestFocusInWindow();
                }
            });
            break;
        }
    }
}
