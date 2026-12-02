package it.niccolo.catalogo.ui;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

/** Anchored form choices. The search field retains focus while its results are open. */
final class FormPopupMenu extends JPanel {
    private static final int OVERLAP = 1;
    private static final int CORNER = 18;
    private static final int MAX_HEIGHT = 234;
    private final JComponent anchor;
    private final Color surface;
    private final JPanel rows = new JPanel();
    private final JScrollPane scroll;
    private final List<JButton> choices = new ArrayList<>();
    private int selected = -1;
    private boolean above;
    private JLayeredPane layer;
    private final AWTEventListener mouseObserver = this::observeMouse;
    private final KeyEventDispatcher keyboard = this::handleKey;
    private final HierarchyListener hierarchy = event -> {
        if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !event.getComponent().isShowing()) close();
    };
    private final HierarchyBoundsListener bounds = new HierarchyBoundsAdapter() {
        @Override public void ancestorMoved(HierarchyEvent event) { close(); }
        @Override public void ancestorResized(HierarchyEvent event) { close(); }
    };

    FormPopupMenu(JComponent anchor) {
        super(new BorderLayout());
        this.anchor = anchor;
        surface = anchor.getBackground();
        setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setOpaque(false);
        scroll = FadeViewport.scrollPane(rows, false, surface, 8);
        setBorder(BorderFactory.createEmptyBorder(6, 8, 8, 8));
        add(scroll, BorderLayout.CENTER);
    }

    JComponent anchor() { return anchor; }

    static FormPopupMenu attachedTo(JComponent anchor) {
        return (FormPopupMenu) anchor.getClientProperty(FormPopupMenu.class);
    }

    boolean isAbove() { return above; }

    void addChoice(String label, Runnable action) {
        addChoice(label, null, action);
    }

    void addChoice(String label, Boolean checked, Runnable action) {
        boolean checkable = checked != null;
        JButton option = new JButton(label);
        option.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        option.setSelected(Boolean.TRUE.equals(checked));
        option.setEnabled(action != null);
        option.setFocusable(false);
        option.setFont(UiTheme.font(14, Font.PLAIN));
        option.setHorizontalAlignment(SwingConstants.LEFT);
        option.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        option.setMaximumSize(new Dimension(Integer.MAX_VALUE, option.getPreferredSize().height));
        option.setAlignmentX(LEFT_ALIGNMENT);
        if (checkable) {
            option.setIcon(UiIcon.checkbox(option.isSelected()));
            option.setIconTextGap(8);
            describeCheck(option, label);
        }
        int index = choices.size();
        option.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent event) { if (option.isEnabled()) select(index, false); }
        });
        if (action != null) option.addActionListener(event -> {
            if (checkable) {
                option.setSelected(!option.isSelected());
                option.setIcon(UiIcon.checkbox(option.isSelected()));
                describeCheck(option, label);
            } else close();
            action.run();
        });
        choices.add(option);
        rows.add(option);
        style(option, false);
    }

    private static void describeCheck(JButton option, String label) {
        option.getAccessibleContext().setAccessibleName(label + (option.isSelected() ? ", selezionato" : ", non selezionato"));
    }

    private void style(JButton option, boolean active) {
        option.setBackground(active ? (UiTheme.HONEYDEW.equals(surface) ? new Color(0xD5EBE9)
                : UiTheme.SURFACE_HIGHLIGHT) : surface);
        option.setForeground(UiTheme.contrastingText(option.getBackground()));
        option.setContentAreaFilled(active);
        option.setOpaque(active);
    }

    void open() {
        if (!anchor.isShowing()) return;
        layer = (JLayeredPane) SwingUtilities.getAncestorOfClass(JLayeredPane.class, anchor);
        if (layer == null) return;
        if (!place()) { layer = null; return; }
        anchor.putClientProperty(FormPopupMenu.class, this);
        layer.add(this, JLayeredPane.POPUP_LAYER, 0);
        layer.repaint(getBounds());
        anchor.repaint();
        Toolkit.getDefaultToolkit().addAWTEventListener(mouseObserver, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_WHEEL_EVENT_MASK);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(keyboard);
        anchor.addHierarchyListener(hierarchy);
        anchor.addHierarchyBoundsListener(bounds);
    }

    private boolean place() {
        Point start = SwingUtilities.convertPoint(anchor, 0, 0, layer);
        int desired = Math.min(MAX_HEIGHT, getPreferredSize().height);
        int below = layer.getHeight() - start.y - anchor.getHeight() + OVERLAP;
        int over = start.y + OVERLAP;
        above = below < desired && over > below;
        int height = Math.min(desired, above ? over : below);
        if (height < 36 || anchor.getWidth() <= 0) return false;
        setBorder(BorderFactory.createEmptyBorder(above ? 8 : 6, 8, above ? 6 : 8, 8));
        setBounds(start.x, above ? start.y + OVERLAP - height : start.y + anchor.getHeight() - OVERLAP,
                anchor.getWidth(), height);
        return true;
    }

    void close() {
        if (layer == null) return;
        Toolkit.getDefaultToolkit().removeAWTEventListener(mouseObserver);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(keyboard);
        anchor.removeHierarchyListener(hierarchy);
        anchor.removeHierarchyBoundsListener(bounds);
        Rectangle bounds = getBounds();
        layer.remove(this);
        layer.repaint(bounds);
        layer = null;
        anchor.putClientProperty(FormPopupMenu.class, null);
        anchor.repaint();
    }

    private void observeMouse(AWTEvent event) {
        if (!(event instanceof MouseEvent mouse)) return;
        Component source = mouse.getComponent();
        if ((mouse.getID() == MouseEvent.MOUSE_PRESSED || mouse.getID() == MouseEvent.MOUSE_WHEEL)
                && !SwingUtilities.isDescendingFrom(source, this)
                && !(source == anchor && anchor instanceof JTextField)) close();
    }

    private boolean handleKey(KeyEvent event) {
        if (event.getID() != KeyEvent.KEY_PRESSED) return false;
        if (event.getComponent() != anchor) { close(); return false; }
        switch (event.getKeyCode()) {
            case KeyEvent.VK_ESCAPE -> close();
            case KeyEvent.VK_TAB, KeyEvent.VK_F11 -> { close(); return false; }
            case KeyEvent.VK_DOWN -> moveSelection(1);
            case KeyEvent.VK_UP -> moveSelection(-1);
            case KeyEvent.VK_ENTER -> {
                if (selected < 0) moveSelection(1);
                if (selected >= 0) choices.get(selected).doClick(0);
            }
            default -> { return false; }
        }
        return true;
    }

    private void moveSelection(int delta) {
        if (choices.isEmpty()) return;
        int origin = selected < 0 && delta < 0 ? 0 : selected;
        for (int step = 1; step <= choices.size(); step++) {
            int index = Math.floorMod(origin + delta * step, choices.size());
            if (choices.get(index).isEnabled()) {
                select(index, true);
                return;
            }
        }
    }

    private void select(int index, boolean reveal) {
        if (selected == index) return;
        if (selected >= 0) style(choices.get(selected), false);
        selected = index;
        JButton option = choices.get(index);
        style(option, true);
        if (reveal) rows.scrollRectToVisible(option.getBounds());
    }

    @Override public boolean contains(int x, int y) {
        return super.contains(x, y) && UiGraphics.pillEnd(getWidth(), getHeight(), above, CORNER, 0).contains(x, y);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(surface);
        g.fill(UiGraphics.pillEnd(getWidth(), getHeight(), above, CORNER, 0));
        boolean highlighted = UiKeyboardNavigation.isHighlighted(anchor);
        boolean light = UiTheme.HONEYDEW.equals(surface);
        g.setColor(light ? (highlighted ? UiTheme.FIELD_FOCUS : UiTheme.FIELD_OUTLINE)
                : (highlighted ? UiTheme.ACCENT : UiTheme.HONEYDEW));
        int stroke = highlighted ? 3 : 1;
        g.setStroke(new BasicStroke(stroke));
        g.draw(UiGraphics.pillEnd(getWidth(), getHeight(), above, CORNER, stroke / 2.0));
        g.dispose();
    }
}
