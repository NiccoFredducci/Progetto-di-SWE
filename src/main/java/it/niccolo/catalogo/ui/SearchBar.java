package it.niccolo.catalogo.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Search input with its icon contained inside a single pill-shaped control. */
final class SearchBar extends JPanel {
    private final RoundedTextField field;
    private boolean highlighted;

    SearchBar(String placeholder) {
        super(new BorderLayout(8, 0));
        setOpaque(false);
        setBackground(UiTheme.HONEYDEW);
        setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));
        setPreferredSize(new Dimension(420, 48));

        JLabel lens = new JLabel(UiIcon.search(UiTheme.SPACE_INDIGO), SwingConstants.CENTER);
        lens.setPreferredSize(new Dimension(24, 24));
        add(lens, BorderLayout.WEST);

        field = new RoundedTextField(placeholder, true);
        field.setEditable(false);
        field.setForeground(new Color(0x666666));
        field.setBackground(UiTheme.HONEYDEW);
        add(field, BorderLayout.CENTER);
    }

    RoundedTextField searchField() {
        return field;
    }

    void setHighlighted(boolean highlighted) {
        if (this.highlighted == highlighted) return;
        this.highlighted = highlighted;
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int diameter = Math.min(UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS * 2,
                Math.min(getWidth(), getHeight()));
        g.setColor(getBackground());
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
        g.setColor(highlighted ? UiTheme.SPACE_INDIGO : UiTheme.DUSK_BLUE);
        UiGraphics.drawRoundedOutline(g, 0, 0, getWidth(), getHeight(),
                UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS, highlighted ? 3 : 1);
        g.dispose();
        super.paintComponent(graphics);
    }
}
