package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.film.application.FilmCatalogController;
import it.niccolo.catalogo.framework.application.CatalogOverview;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Scrollable film groups, with an expanded viewport and no visible scrollbars. */
final class CatalogRowsPanel extends JPanel {
    private static final int HORIZONTAL_FADE = UiMetrics.CATALOG_HORIZONTAL_FADE;
    private static final int VERTICAL_FADE = UiMetrics.CATALOG_VERTICAL_FADE;
    private static final int ROW_INSET = HORIZONTAL_FADE + 10;
    private final FilmCatalogController controller;
    private final UUID profileId;
    private final BiConsumer<CatalogOverview.Entry, RoundedCardButton> openDetails;
    private final PageContents contents = new PageContents();
    private final FadeViewport vertical = new FadeViewport(false, VERTICAL_FADE);
    private final Map<UUID, RoundedCardButton> firstButtons = new HashMap<>();
    private final Map<CardKey, RoundedCardButton> buttons = new HashMap<>();
    private final List<RowNavigation> navigation = new ArrayList<>();
    private final List<MarqueeTitle> titles = new ArrayList<>();
    private final Timer animation = new Timer(45, event -> titles.forEach(MarqueeTitle::animate));
    private String query = "";

    private record CardKey(String group, UUID sectionId, UUID mediaId) { }

    CatalogRowsPanel(FilmCatalogController controller, UUID profileId,
                     BiConsumer<CatalogOverview.Entry, RoundedCardButton> openDetails) {
        super(new BorderLayout());
        this.controller = controller;
        this.profileId = profileId;
        this.openDetails = openDetails;
        setOpaque(false);
        JScrollPane scroll = scrollPane(contents, vertical);
        scroll.addMouseWheelListener(this::scrollVertical);
        add(scroll, BorderLayout.CENTER);
        reload();
    }

    void scrollVertical(MouseWheelEvent event) {
        if (event.isConsumed()) return;
        vertical.moveBy(wheelDistance(event, 32));
        event.consume();
    }

    private static int wheelDistance(MouseWheelEvent event, int unit) {
        return (int) Math.round(event.getPreciseWheelRotation() * Math.max(1, event.getScrollAmount()) * unit);
    }

    void search(String value) {
        query = value;
        reload();
        vertical.moveTo(0);
    }

    void reload() {
        var rows = controller.rows(profileId, query);
        contents.removeAll();
        firstButtons.clear();
        buttons.clear();
        navigation.clear();
        titles.clear();
        Map<UUID, PosterIcon> posters = new HashMap<>();
        if (rows.isEmpty()) {
            JLabel empty = new JLabel(FilmCatalogController.isSearching(query)
                    ? "Nessun film corrispondente." : "Il catalogo è ancora vuoto.");
            empty.setForeground(UiTheme.HONEYDEW);
            empty.setFont(UiTheme.font(16, Font.PLAIN));
            empty.setBorder(BorderFactory.createEmptyBorder(0, ROW_INSET, 0, ROW_INSET));
            contents.add(empty);
        }
        boolean searching = FilmCatalogController.isSearching(query);
        for (FilmCatalogController.Row row : rows) {
            RowNavigation rowNavigation = new RowNavigation(navigation.size());
            navigation.add(rowNavigation);
            contents.add(group(row, rowNavigation, posters, searching));
            contents.add(Box.createVerticalStrut(row.films().isEmpty() ? UiMetrics.BUTTON_MARGIN : UiMetrics.PAGE_PADDING));
        }
        contents.revalidate();
        contents.repaint();
    }

    RoundedCardButton replacementFor(RoundedCardButton original, UUID mediaId) {
        Object key = original.getClientProperty(CardKey.class);
        RoundedCardButton sameRow = buttons.get(key);
        return sameRow == null ? firstButtons.get(mediaId) : sameRow;
    }

    private JPanel group(FilmCatalogController.Row row, RowNavigation rowNavigation,
                         Map<UUID, PosterIcon> posters, boolean searching) {
        JPanel group = new JPanel();
        group.setOpaque(false);
        group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
        JPanel heading = new JPanel(new BorderLayout(0, 6));
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(0, ROW_INSET, 0, ROW_INSET));
        JLabel title = new JLabel(row.name());
        title.setFont(UiTheme.font(21, Font.BOLD));
        title.setForeground(UiTheme.HONEYDEW);
        heading.add(title, BorderLayout.CENTER);
        if (!searching && row.sectionId() != null) {
            FlatButton remove = FlatButton.circle(UiIcon.minus(), UiMetrics.SECTION_DELETE_BUTTON_SIZE);
            remove.setToolTipText("Elimina genere " + row.name());
            remove.getAccessibleContext().setAccessibleName("Elimina genere " + row.name());
            remove.addActionListener(event -> deleteSection(row, rowNavigation));
            rowNavigation.remove = remove;
            UiKeyboardNavigation.setArrowNavigator(remove, key -> moveSelection(rowNavigation, -1, key));
            heading.add(remove, BorderLayout.EAST);
        }
        JPanel divider = new JPanel();
        divider.setBackground(UiTheme.OUTLINE);
        divider.setPreferredSize(new Dimension(1, 1));
        heading.add(divider, BorderLayout.SOUTH);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, heading.getPreferredSize().height));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.add(heading);

        if (!row.films().isEmpty()) {
            group.add(Box.createVerticalStrut(12));
            JPanel cards = new JPanel();
            cards.setOpaque(false);
            cards.setLayout(new BoxLayout(cards, BoxLayout.X_AXIS));
            cards.setBorder(BorderFactory.createEmptyBorder(0, ROW_INSET, 0, ROW_INSET));
            FadeViewport horizontal = new FadeViewport(true, HORIZONTAL_FADE);
            HorizontalDrag drag = new HorizontalDrag(horizontal);
            drag.install(cards);
            for (var entry : row.films()) {
                if (!rowNavigation.cards.isEmpty()) cards.add(Box.createHorizontalStrut(UiMetrics.BUTTON_MARGIN * 2));
                cards.add(filmCard(row, rowNavigation, entry, posters.computeIfAbsent(entry.media().id(),
                        id -> new PosterIcon(entry.media(), UiMetrics.CATALOG_CARD_WIDTH)), drag));
            }
            JScrollPane scroller = scrollPane(cards, horizontal);
            scroller.addMouseWheelListener(event -> {
                if (event.isShiftDown()) {
                    horizontal.moveBy(wheelDistance(event, 36));
                    event.consume();
                } else scrollVertical(event);
            });
            scroller.setAlignmentX(Component.LEFT_ALIGNMENT);
            int rowHeight = UiMetrics.CATALOG_CARD_HEIGHT + 25;
            scroller.setPreferredSize(new Dimension(1, rowHeight));
            scroller.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowHeight));
            group.add(scroller);
        } else {
            JLabel empty = new JLabel("Nessun film in questo genere.");
            empty.setFont(UiTheme.font(13, Font.PLAIN));
            empty.setForeground(UiTheme.HONEYDEW);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            group.add(empty);
        }
        return group;
    }

    private JPanel filmCard(FilmCatalogController.Row row, RowNavigation rowNavigation,
                            CatalogOverview.Entry entry, PosterIcon poster, HorizontalDrag drag) {
        RoundedCardButton button = new RoundedCardButton();
        button.setBackground(UiTheme.DUSK_BLUE);
        button.setPreferredSize(new Dimension(UiMetrics.CATALOG_CARD_WIDTH, UiMetrics.CATALOG_CARD_HEIGHT));
        button.setMinimumSize(button.getPreferredSize());
        button.setMaximumSize(button.getPreferredSize());
        button.setFullBleedIcon(poster);
        button.setToolTipText(entry.media().title());
        button.getAccessibleContext().setAccessibleName("Dettagli film " + entry.media().title());
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.addActionListener(event -> openDetails.accept(entry, button));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        int column = rowNavigation.cards.size();
        rowNavigation.cards.add(button);
        UiKeyboardNavigation.setArrowNavigator(button, key -> moveSelection(rowNavigation, column, key));
        drag.install(button);
        CardKey key = new CardKey(row.name(), row.sectionId(), entry.media().id());
        button.putClientProperty(CardKey.class, key);
        buttons.put(key, button);
        firstButtons.putIfAbsent(entry.media().id(), button);
        JPanel card = new JPanel();
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(button);
        MarqueeTitle title = new MarqueeTitle(entry.media().title());
        titles.add(title);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        drag.install(title);
        card.add(title);
        card.setMaximumSize(card.getPreferredSize());
        return card;
    }

    private Component moveSelection(RowNavigation row, int column, int key) {
        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_RIGHT) {
            if (column < 0) return key == KeyEvent.VK_LEFT && !row.cards.isEmpty() ? row.cards.getLast() : null;
            int next = column + (key == KeyEvent.VK_LEFT ? -1 : 1);
            if (next >= 0 && next < row.cards.size()) return row.cards.get(next);
            return key == KeyEvent.VK_RIGHT ? row.remove : null;
        }
        int delta = key == KeyEvent.VK_UP ? -1 : 1;
        for (int i = row.index + delta; i >= 0 && i < navigation.size(); i += delta) {
            Component preferred = navigation.get(i).target(column);
            if (preferred != null) return preferred;
        }
        return null;
    }

    private void deleteSection(FilmCatalogController.Row row, RowNavigation old) {
        Object[] options = {"Elimina", "Annulla"};
        int result = JOptionPane.showOptionDialog(this,
                "Eliminare il genere «" + row.name() + "»?\nI film rimarranno nel catalogo e perderanno soltanto questo genere.",
                "Conferma eliminazione", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[1]);
        if (result != 0) return;
        try {
            controller.deleteSection(row.sectionId());
            reload();
            if (getFocusCycleRootAncestor() instanceof JComponent screen) {
                UiKeyboardNavigation.refreshControls(screen);
                Component next = navigation.isEmpty() ? null : navigation.get(Math.min(old.index, navigation.size() - 1)).target(-1);
                if (next == null) next = screen.getFocusTraversalPolicy().getDefaultComponent(screen);
                Component focus = next;
                if (focus != null) SwingUtilities.invokeLater(focus::requestFocusInWindow);
            }
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Impossibile eliminare il genere",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JScrollPane scrollPane(JPanel content, FadeViewport viewport) {
        JScrollPane scroll = new JScrollPane(JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.setViewport(viewport);
        viewport.setView(content);
        scroll.setWheelScrollingEnabled(false);
        return scroll;
    }

    @Override public void addNotify() { super.addNotify(); animation.start(); }
    @Override public void removeNotify() { animation.stop(); super.removeNotify(); }

    private static final class RowNavigation {
        final int index;
        final List<RoundedCardButton> cards = new ArrayList<>();
        FlatButton remove;
        RowNavigation(int index) { this.index = index; }
        Component target(int column) {
            if (column < 0 && remove != null) return remove;
            return cards.isEmpty() ? remove : cards.get(Math.min(Math.max(0, column), cards.size() - 1));
        }
    }

    /** The press becomes a drag only after a threshold; disarming prevents film activation. */
    private static final class HorizontalDrag extends MouseAdapter {
        private final FadeViewport viewport;
        private int initialX;
        private int initialPosition;
        private boolean pressed;
        private boolean dragging;
        private AbstractButton pressedButton;
        HorizontalDrag(FadeViewport viewport) { this.viewport = viewport; }
        void install(Component component) {
            component.addMouseListener(this);
            component.addMouseMotionListener(this);
        }
        @Override public void mousePressed(MouseEvent event) {
            if (!SwingUtilities.isLeftMouseButton(event)) return;
            pressed = true;
            dragging = false;
            initialX = event.getXOnScreen();
            initialPosition = viewport.position();
            pressedButton = event.getComponent() instanceof AbstractButton button ? button : null;
        }
        @Override public void mouseDragged(MouseEvent event) {
            if (!pressed) return;
            int delta = event.getXOnScreen() - initialX;
            if (!dragging && Math.abs(delta) < UiMetrics.CATALOG_DRAG_THRESHOLD) return;
            dragging = true;
            disarm();
            viewport.moveTo(initialPosition - delta);
        }
        private void disarm() {
            if (pressedButton != null) {
                pressedButton.getModel().setArmed(false);
                pressedButton.getModel().setPressed(false);
            }
        }
        @Override public void mouseReleased(MouseEvent event) {
            if (dragging) disarm();
            pressed = dragging = false;
            pressedButton = null;
        }
    }

    /** Full-width scroll target, but each row keeps the centered nominal page width. */
    private static final class PageContents extends JPanel implements Scrollable {
        PageContents() { setOpaque(false); setLayout(null); }
        @Override public Dimension getPreferredSize() {
            int height = VERTICAL_FADE * 2;
            for (Component component : getComponents()) height += component.getPreferredSize().height;
            return new Dimension(UiMetrics.CATALOG_PAGE_WIDTH + 2 * HORIZONTAL_FADE, height);
        }
        @Override public void doLayout() {
            int width = Math.min(UiMetrics.CATALOG_PAGE_WIDTH + 2 * HORIZONTAL_FADE,
                    Math.max(0, getWidth() - 2 * Math.max(0, UiMetrics.PAGE_PADDING - HORIZONTAL_FADE)));
            int y = VERTICAL_FADE;
            for (Component component : getComponents()) {
                int height = component.getPreferredSize().height;
                component.setBounds((getWidth() - width) / 2, y, width, height);
                y += height;
            }
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(900, 600); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 32; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(32, visible.height - 32);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
