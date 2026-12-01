package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.application.CatalogOverview;
import it.niccolo.catalogo.film.application.FilmCatalogController;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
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

    public CatalogApplicationWindow(CatalogService catalog, Runnable onClose) {
        super("Catalogo multimediale");
        this.catalog = Objects.requireNonNull(catalog);
        films = new FilmCatalogController(catalog);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(960, 650));
        setSize(1200, 800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.SPACE_INDIGO);
        setContentPane(pages);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) {
                dispose();
                onClose.run();
            }
        });
        showChooser();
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
        FlatButton profileButton = new FlatButton(activeProfile.name());
        profileButton.setIcon(UiIcon.profile());
        profileButton.setHorizontalAlignment(SwingConstants.LEFT);
        profileButton.addActionListener(event -> showProfileMenu(profileButton));
        header.add(profileButton, BorderLayout.WEST);

        rows = new CatalogRowsPanel(films, activeProfile.id(), (entry, opener) -> showFilmDetails(screen, entry, opener));
        SearchBar search = new SearchBar("Cerca film", query -> {
            rows.search(query);
            UiKeyboardNavigation.refreshControls(screen);
        });
        header.add(search, BorderLayout.CENTER);

        FlatButton actions = new FlatButton("Aggiungi");
        actions.setIcon(UiIcon.clapper());
        actions.getAccessibleContext().setAccessibleName("Azioni catalogo");
        actions.addActionListener(event -> showCatalogActions(actions, screen));
        header.add(actions, BorderLayout.EAST);
        screen.add(header, BorderLayout.NORTH);

        CatalogRowsPanel contentRows = rows;
        screen.add(contentRows, BorderLayout.CENTER);
        screen.addMouseWheelListener(contentRows::scrollVertical);

        FlatButton authors = new FlatButton("Autori");
        authors.setIcon(UiIcon.director());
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
        JPopupMenu menu = new JPopupMenu();
        JMenuItem settings = new JMenuItem("Impostazioni profilo");
        settings.addActionListener(event -> showEditor(activeProfile));
        JMenuItem exit = new JMenuItem("Esci dal profilo");
        exit.addActionListener(event -> {
            activeProfile = null;
            showChooser();
        });
        menu.add(settings);
        menu.add(exit);
        menu.show(anchor, 0, anchor.getHeight());
    }

    private void showCatalogActions(FlatButton anchor, JPanel screen) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem film = new JMenuItem("Aggiungi film");
        film.addActionListener(event -> showDestination(CatalogDestinationPanel.Page.FILM));
        JMenuItem author = new JMenuItem("Aggiungi autore");
        author.addActionListener(event -> showDestination(CatalogDestinationPanel.Page.AUTHOR));
        JMenuItem section = new JMenuItem("Aggiungi genere");
        section.addActionListener(event -> showSectionOverlay(screen, anchor));
        menu.add(film);
        menu.add(author);
        menu.add(section);
        menu.show(anchor, 0, anchor.getHeight());
    }

    private void showDestination(CatalogDestinationPanel.Page page) {
        pages.removeAll();
        pages.add(new CatalogDestinationPanel(page, this::showCatalog), DESTINATION);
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
            if (!original.preferredMediaIds().equals(activeProfile.preferredMediaIds())) {
                rows.reload();
                UiKeyboardNavigation.refreshControls(screen);
                restored = rows.replacementFor(opener, entry.media().id());
                if (restored == null) restored = (javax.swing.JComponent) screen.getFocusTraversalPolicy().getDefaultComponent(screen);
            }
            UiKeyboardNavigation.resumeAfterOverlay(screen, restored, dismissed);
            root.setGlassPane(previous);
            screen.revalidate();
            screen.repaint();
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
        pages.add(new AuthorsGridPanel(films, activeProfile.id(), this::showCatalog), AUTHORS);
        showCard(AUTHORS);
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
