package it.niccolo.catalogo.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JTextField;

final class RoundedTextField extends JTextField {
    private boolean highlighted;
    private final boolean embeddedInPill;

    RoundedTextField(String value) {
        this(value, false);
    }

    RoundedTextField(String value, boolean embeddedInPill) {
        super(value);
        this.embeddedInPill = embeddedInPill;
        setOpaque(false);
        if (embeddedInPill) {
            setBorder(BorderFactory.createEmptyBorder(0, 2, 0, UiMetrics.BUTTON_PADDING_HORIZONTAL));
        } else {
            updateFocusBorder(false);
        }
    }

    RoundedTextField(int columns) {
        this("");
        setColumns(columns);
    }

    void setHighlighted(boolean highlighted) {
        if (this.highlighted == highlighted) return;
        this.highlighted = highlighted;
        if (embeddedInPill && getParent() instanceof SearchBar searchBar) {
            searchBar.setHighlighted(highlighted);
            return;
        }
        if (embeddedInPill) return;
        updateFocusBorder(highlighted);
    }

    private void updateFocusBorder(boolean focused) {
        setBorder(new UiRoundedBorder(focused ? UiTheme.SPACE_INDIGO : UiTheme.DUSK_BLUE,
                focused ? 3 : 1, UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS,
                UiMetrics.BUTTON_PADDING_VERTICAL, UiMetrics.BUTTON_PADDING_HORIZONTAL));
    }

    @Override protected void paintComponent(Graphics graphics) {
        if (embeddedInPill) {
            super.paintComponent(graphics);
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int diameter = Math.min(UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS * 2,
                Math.min(getWidth(), getHeight()));
        g.setColor(getBackground());
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
        g.dispose();
        super.paintComponent(graphics);
    }
}
