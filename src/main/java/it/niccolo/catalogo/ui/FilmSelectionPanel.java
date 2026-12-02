package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.domain.CatalogMedia;
import java.awt.*;
import java.text.Collator;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Search and select existing works without creating new catalog entries. */
final class FilmSelectionPanel extends JPanel {
    private final RoundedTextField search = new RoundedTextField(20);
    private FormPopupMenu results;
    private final DefaultListModel<CatalogMedia> chosen = new DefaultListModel<>();
    private final JList<CatalogMedia> list = new JList<>(chosen);
    private final List<CatalogMedia> films;
    private final Runnable changed;
    private boolean updating;
    private boolean updateQueued;

    FilmSelectionPanel(List<CatalogMedia> films, Set<UUID> initial, Runnable changed) {
        super(new BorderLayout(0, 6));
        this.films = films.stream().sorted(Comparator.comparing(CatalogMedia::title,
                Collator.getInstance(Locale.ITALIAN))).toList();
        this.changed = changed;
        setOpaque(false);
        search.setBackground(UiTheme.HONEYDEW);
        search.setForeground(UiTheme.SPACE_INDIGO);
        search.setToolTipText("Cerca un film esistente per titolo");
        search.setPlaceholder("Cerca un film per titolo");
        search.getAccessibleContext().setAccessibleName("Cerca un film per titolo");
        search.setFont(UiTheme.font(16, Font.PLAIN));
        add(search, BorderLayout.NORTH);
        list.setCellRenderer((source, value, index, selected, focused) -> {
            JLabel label = new JLabel(value.title()) {
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (selected) {
                        g.setColor(UiTheme.SPACE_INDIGO);
                        g.fillRoundRect(2, 2, getWidth()-4, getHeight()-4, 18, 18);
                        g.setColor(UiTheme.HONEYDEW);
                        UiGraphics.drawRoundedOutline(g, 2, 2, getWidth()-4, getHeight()-4, 9, 1);
                    }
                    g.dispose();
                    super.paintComponent(graphics);
                }
            };
            label.setFont(UiTheme.font(14, Font.PLAIN));
            label.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
            label.setOpaque(false);
            label.setForeground(UiTheme.HONEYDEW);
            return label;
        });
        list.setOpaque(false); list.setFont(UiTheme.font(14,Font.PLAIN));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(32);
        JScrollPane scroll = new JScrollPane() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(UiTheme.DUSK_BLUE);
                int arc = UiMetrics.FILM_SELECTION_CORNER_RADIUS * 2;
                g.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, arc, arc);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        FadeViewport.installOn(scroll, list, false, UiTheme.DUSK_BLUE, 10);
        scroll.setViewportBorder(null);
        scroll.setBorder(new UiRoundedBorder(UiTheme.HONEYDEW, 1,
                UiMetrics.FILM_SELECTION_CORNER_RADIUS, 4, 8));
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setBackground(UiTheme.DUSK_BLUE);
        scroll.setPreferredSize(new Dimension(100, 112));
        JPanel selection = new JPanel(new CardLayout());
        selection.setOpaque(false);
        selection.add(scroll, "films");
        JLabel empty = new JLabel(this.films.isEmpty() ? "Non ci sono ancora film nel catalogo."
                : "Nessun film selezionato. Cerca un titolo qui sopra.", SwingConstants.CENTER);
        empty.setForeground(UiTheme.HONEYDEW);
        empty.setFont(UiTheme.font(14, Font.PLAIN));
        empty.setBorder(scroll.getBorder());
        selection.add(empty, "empty");
        add(selection, BorderLayout.CENTER);
        FlatButton remove = new FlatButton("Rimuovi film selezionato");
        remove.addActionListener(e -> { int index = list.getSelectedIndex(); if (index >= 0) { chosen.remove(index); changed.run(); } });
        add(remove, BorderLayout.SOUTH);
        this.films.stream().filter(f -> initial.contains(f.id())).forEach(chosen::addElement);
        Runnable refreshSelection = () -> {
            ((CardLayout) selection.getLayout()).show(selection, chosen.isEmpty() ? "empty" : "films");
            remove.setEnabled(!list.isSelectionEmpty());
        };
        chosen.addListDataListener(new javax.swing.event.ListDataListener() {
            @Override public void intervalAdded(javax.swing.event.ListDataEvent e) { refreshSelection.run(); }
            @Override public void intervalRemoved(javax.swing.event.ListDataEvent e) { refreshSelection.run(); }
            @Override public void contentsChanged(javax.swing.event.ListDataEvent e) { refreshSelection.run(); }
        });
        list.addListSelectionListener(event -> refreshSelection.run());
        search.setEnabled(!this.films.isEmpty());
        refreshSelection.run();
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateResults(); }
            public void removeUpdate(DocumentEvent e) { updateResults(); }
            public void changedUpdate(DocumentEvent e) { updateResults(); }
        });
        search.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent event) { updateResults(); }
            @Override public void focusLost(java.awt.event.FocusEvent event) { closeResults(); }
        });
        search.addActionListener(e -> { var matches = matches(); if (!matches.isEmpty()) select(matches.getFirst()); });
    }

    Set<UUID> selected() {
        Set<UUID> ids = new LinkedHashSet<>();
        for (int i = 0; i < chosen.size(); i++) ids.add(chosen.get(i).id());
        return ids;
    }

    private List<CatalogMedia> matches() {
        String query = normalize(search.getText());
        if (query.isBlank()) return List.of();
        Set<UUID> ids = selected();
        return films.stream().filter(f -> !ids.contains(f.id()) && normalize(f.title()).contains(query)).limit(12).toList();
    }

    private static String normalize(String value) {
        return java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFKD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).strip().replaceAll("\\s+", " ");
    }

    private void updateResults() {
        if (updating || updateQueued) return;
        updateQueued = true;
        SwingUtilities.invokeLater(() -> {
            updateQueued = false;
            closeResults();
            if (!search.isShowing() || !search.hasFocus()) return;
            if (search.getText().isBlank()) return;
            results = new FormPopupMenu(search);
            List<CatalogMedia> matches = matches();
            for (CatalogMedia film : matches) {
                results.addChoice(film.title(), () -> select(film));
            }
            if (matches.isEmpty()) {
                results.addChoice("Nessun film trovato", null);
            }
            results.open();
        });
    }

    private void closeResults() {
        if (results == null) return;
        results.close();
        results = null;
    }

    private void select(CatalogMedia film) {
        if (!selected().contains(film.id())) { chosen.addElement(film); list.ensureIndexIsVisible(chosen.size()-1); }
        closeResults();
        updating = true;
        search.setText("");
        updating = false;
        changed.run();
        search.requestFocusInWindow();
    }
}
