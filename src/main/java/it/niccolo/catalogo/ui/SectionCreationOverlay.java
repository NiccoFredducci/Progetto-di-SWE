package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.application.DuplicateCatalogSectionNameException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JLayeredPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/** Full-window, dismissible overlay for creating a catalog section. */
final class SectionCreationOverlay extends JPanel {
    private final CatalogService catalog;
    private final Runnable dismissed;
    private final RoundedTextField name = new RoundedTextField("");
    private FilmSelectionPanel films;
    private final JLabel error = new JLabel(" ", SwingConstants.LEFT);
    private final JPanel surface = new JPanel(new BorderLayout());

    SectionCreationOverlay(CatalogService catalog, Runnable dismissed) {
        this.catalog = catalog;
        this.dismissed = dismissed;
        setOpaque(false);
        setLayout(new BorderLayout());
        setFocusable(true);
        surface.setOpaque(false);
        // Keep the search popup on the same glass pane as its form and above it.
        JLayeredPane layers = new JLayeredPane() {
            @Override public void doLayout() { surface.setBounds(0, 0, getWidth(), getHeight()); }
        };
        layers.add(surface, JLayeredPane.DEFAULT_LAYER);
        add(layers, BorderLayout.CENTER);

        JPanel top = backgroundRegion(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN,
                UiMetrics.PAGE_PADDING, 0, UiMetrics.PAGE_PADDING));
        FlatButton close = new FlatButton("Indietro");
        close.setIcon(UiIcon.back());
        close.addActionListener(event -> close());
        top.add(close, BorderLayout.WEST);
        surface.add(top, BorderLayout.NORTH);

        JPanel center = backgroundRegion(new GridBagLayout());
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(620, 260));
        // Events within the form do not dismiss the overlay.
        form.addMouseListener(new MouseAdapter() { });
        JLabel title = new JLabel("Nome del genere", SwingConstants.LEFT);
        title.setForeground(UiTheme.HONEYDEW);
        title.setFont(UiTheme.font(18, Font.PLAIN));
        name.setFont(UiTheme.font(18, Font.PLAIN));
        name.setBackground(UiTheme.HONEYDEW);
        name.setForeground(UiTheme.SPACE_INDIGO);
        error.setForeground(UiTheme.ERROR_RED);
        error.setFont(UiTheme.font(14, Font.PLAIN));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 8, 0);
        form.add(title, c);
        c.gridy++;
        c.insets = new Insets(0, 0, 2, 0);
        form.add(name, c);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        form.add(error, c);
        var existingFilms = catalog.media();
        if (!existingFilms.isEmpty()) {
            films = new FilmSelectionPanel(existingFilms, java.util.Set.of(), () -> {});
            c.gridy++; form.add(new JLabel("Film esistenti (facoltativo)") {{ setForeground(UiTheme.HONEYDEW); }}, c);
            c.gridy++; form.add(films, c);
            form.setPreferredSize(new Dimension(620, 365));
        } else {
            JLabel empty = new JLabel("Non ci sono ancora film da associare a questo genere.");
            empty.setForeground(UiTheme.HONEYDEW);
            c.gridy++;
            form.add(empty, c);
        }
        center.add(form);
        surface.add(center, BorderLayout.CENTER);

        JPanel bottom = backgroundRegion(new BorderLayout());
        FlatButton save = new FlatButton("Salva");
        save.addActionListener(event -> save());
        name.addActionListener(event -> save());
        name.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() { public void insertUpdate(javax.swing.event.DocumentEvent e) { error.setText(" "); } public void removeUpdate(javax.swing.event.DocumentEvent e) { error.setText(" "); } public void changedUpdate(javax.swing.event.DocumentEvent e) { error.setText(" "); } });
        JPanel saveSlot = new JPanel(new BorderLayout());
        saveSlot.setOpaque(false);
        saveSlot.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent event) { close(); }
        });
        saveSlot.setBorder(BorderFactory.createEmptyBorder(0, 0, UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_PADDING));
        saveSlot.add(save, BorderLayout.EAST);
        bottom.add(saveSlot, BorderLayout.EAST);
        surface.add(bottom, BorderLayout.SOUTH);

        UiKeyboardNavigation.install(this, this::close);
        SwingUtilities.invokeLater(() -> name.requestFocusInWindow());
    }

    private JPanel backgroundRegion(java.awt.LayoutManager layout) {
        JPanel region = new JPanel(layout);
        region.setOpaque(false);
        region.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent event) { close(); }
        });
        return region;
    }

    private void save() {
        try {
            catalog.createSection(name.getText(), films == null ? java.util.Set.of() : films.selected());
            close();
        } catch (DuplicateCatalogSectionNameException exception) {
            error.setText("Esiste già un genere con un nome equivalente.");
            name.requestFocusInWindow();
        } catch (RuntimeException exception) {
            error.setText(name.getText().isBlank() ? "Il nome del genere è obbligatorio."
                    : exception.getMessage() == null ? "Nome del genere non valido." : exception.getMessage());
            name.requestFocusInWindow();
        }
    }

    private void close() {
        dismissed.run();
    }

    @Override protected void paintComponent(java.awt.Graphics graphics) {
        java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
        super.paintComponent(graphics);
    }
}
