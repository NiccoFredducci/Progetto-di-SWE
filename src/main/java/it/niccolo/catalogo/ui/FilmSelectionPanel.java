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
    private final FormPopupMenu results = new FormPopupMenu();
    private final DefaultListModel<CatalogMedia> chosen = new DefaultListModel<>();
    private final JList<CatalogMedia> list = new JList<>(chosen);
    private final List<CatalogMedia> films;
    private final Runnable changed;
    private boolean updating;

    FilmSelectionPanel(List<CatalogMedia> films, Set<UUID> initial, Runnable changed) {
        super(new BorderLayout(0, 6));
        this.films = films.stream().sorted(Comparator.comparing(CatalogMedia::title,
                Collator.getInstance(Locale.ITALIAN))).toList();
        this.changed = changed;
        setOpaque(false);
        search.setBackground(UiTheme.HONEYDEW);
        search.setForeground(UiTheme.SPACE_INDIGO);
        search.setToolTipText("Cerca un film esistente per titolo");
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
        JScrollPane scroll = new JScrollPane(list) {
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
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setViewportBorder(null);
        scroll.setBorder(new UiRoundedBorder(UiTheme.HONEYDEW, 1,
                UiMetrics.FILM_SELECTION_CORNER_RADIUS, 4, 8));
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        UiScrollBar.style(scroll);
        scroll.getVerticalScrollBar().setBackground(UiTheme.DUSK_BLUE);
        scroll.setPreferredSize(new Dimension(100, 112));
        add(scroll, BorderLayout.CENTER);
        FlatButton remove = new FlatButton("Rimuovi film selezionato");
        remove.addActionListener(e -> { int index = list.getSelectedIndex(); if (index >= 0) { chosen.remove(index); changed.run(); } });
        add(remove, BorderLayout.SOUTH);
        this.films.stream().filter(f -> initial.contains(f.id())).forEach(chosen::addElement);
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateResults(); }
            public void removeUpdate(DocumentEvent e) { updateResults(); }
            public void changedUpdate(DocumentEvent e) { updateResults(); }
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
        if (updating) return;
        SwingUtilities.invokeLater(() -> {
            if (!search.isShowing() || !search.hasFocus()) return;
            results.setVisible(false);
            results.removeAll();
            if (search.getText().isBlank()) return;
            for (CatalogMedia film : matches()) {
                JMenuItem item = FormPopupMenu.item(film.title());
                item.addActionListener(e -> select(film));
                results.add(item);
            }
            if (results.getComponentCount() == 0) {
                JMenuItem empty = FormPopupMenu.item("Nessun film trovato"); empty.setEnabled(false); results.add(empty);
            }
            results.setFocusable(false);
            results.openBelowOrAbove(search);
        });
    }

    private void select(CatalogMedia film) {
        if (!selected().contains(film.id())) { chosen.addElement(film); list.ensureIndexIsVisible(chosen.size()-1); }
        results.setVisible(false);
        updating = true;
        search.setText("");
        updating = false;
        changed.run();
        search.requestFocusInWindow();
    }
}
