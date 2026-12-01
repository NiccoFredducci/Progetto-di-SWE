package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

/** Window and minimal navigation shell for the profile-focused phase. */
public final class CatalogApplicationWindow extends JFrame {
    private static final String CHOOSER = "chooser";
    private static final String EDITOR = "editor";
    private static final String CATALOG = "catalog";
    private static final String DESTINATION = "destination";
    private static final String AUTHORS = "authors";

    private final CatalogService catalog;
    private final JPanel pages = new JPanel(new java.awt.CardLayout());
    private CatalogProfile activeProfile;

    public CatalogApplicationWindow(CatalogService catalog, Runnable onClose) {
        super("Catalogo multimediale");
        this.catalog = Objects.requireNonNull(catalog);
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
        pages.removeAll();
        pages.add(buildCatalogShell(), CATALOG);
        showCard(CATALOG);
    }

    private JPanel buildCatalogShell() {
        JPanel screen = new JPanel(new BorderLayout(0, UiMetrics.PAGE_PADDING));
        screen.setBackground(UiTheme.SPACE_INDIGO);
        screen.setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN,
                UiMetrics.PAGE_PADDING, UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_PADDING));

        JPanel header = new JPanel(new BorderLayout(24, 0));
        header.setOpaque(false);
        FlatButton profileButton = new FlatButton(activeProfile.name());
        profileButton.setIcon(UiIcon.profile());
        profileButton.setHorizontalAlignment(SwingConstants.LEFT);
        profileButton.addActionListener(event -> showProfileMenu(profileButton));
        header.add(profileButton, BorderLayout.WEST);

        SearchBar search = new SearchBar("La ricerca sarà disponibile in una fase successiva");
        header.add(search, BorderLayout.CENTER);

        FlatButton actions = new FlatButton("Aggiungi");
        actions.setIcon(UiIcon.clapper());
        actions.getAccessibleContext().setAccessibleName("Azioni catalogo");
        actions.addActionListener(event -> showCatalogActions(actions, screen));
        header.add(actions, BorderLayout.EAST);
        screen.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        JLabel message = new JLabel("Catalogo condiviso", SwingConstants.CENTER);
        message.setForeground(UiTheme.HONEYDEW);
        message.setFont(UiTheme.font(25, Font.PLAIN));
        message.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        JPanel notice = new JPanel(new java.awt.GridLayout(2, 1, 0, 8));
        notice.setOpaque(false);
        notice.add(message);
        JLabel details = new JLabel("La selezione e la gestione dei profili sono attive. "
                + "La consultazione del catalogo arriverà in una fase successiva.", SwingConstants.CENTER);
        details.setForeground(UiTheme.HONEYDEW);
        details.setFont(UiTheme.font(15, Font.PLAIN));
        notice.add(details);
        center.add(notice);
        screen.add(center, BorderLayout.CENTER);

        FlatButton authors = new FlatButton("Autori");
        authors.setIcon(UiIcon.director());
        authors.addActionListener(event -> showAuthors());
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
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

    private void showAuthors() {
        pages.removeAll();
        pages.add(new AuthorsGridPanel(catalog, this::showCatalog), AUTHORS);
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
