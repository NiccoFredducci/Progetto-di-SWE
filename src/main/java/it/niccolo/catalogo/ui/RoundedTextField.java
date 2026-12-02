package it.niccolo.catalogo.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JTextField;

final class RoundedTextField extends JTextField {
    private boolean highlighted;
    private final boolean embeddedInPill;
    private String placeholder = "";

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

    void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
        repaint();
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
        setBorder(new UiRoundedBorder(focused ? UiTheme.FIELD_FOCUS : UiTheme.FIELD_OUTLINE,
                focused ? 3 : 1, UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS,
                UiMetrics.BUTTON_PADDING_VERTICAL, UiMetrics.BUTTON_PADDING_HORIZONTAL));
    }

    @Override protected void paintComponent(Graphics graphics) {
        if (!embeddedInPill) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int diameter = Math.min(UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS * 2,
                    Math.min(getWidth(), getHeight()));
            g.setColor(getBackground());
            FormPopupMenu popup = FormPopupMenu.attachedTo(this);
            if (popup == null) g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
            else g.fill(UiGraphics.pillEnd(getWidth(), getHeight(), !popup.isAbove(), diameter / 2.0, 0));
            g.dispose();
        }
        super.paintComponent(graphics);
        if (getText().isEmpty() && !placeholder.isEmpty()) {
            Graphics hint = graphics.create();
            hint.setColor(new java.awt.Color(0x576676));
            hint.setFont(getFont());
            var metrics = hint.getFontMetrics();
            hint.drawString(placeholder, getInsets().left,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            hint.dispose();
        }
    }

    @Override protected void paintBorder(Graphics graphics) {
        FormPopupMenu popup = FormPopupMenu.attachedTo(this);
        if (popup == null) {
            super.paintBorder(graphics);
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int stroke = highlighted ? 3 : 1;
        g.setColor(highlighted ? UiTheme.FIELD_FOCUS : UiTheme.FIELD_OUTLINE);
        g.setStroke(new java.awt.BasicStroke(stroke));
        g.draw(UiGraphics.pillEnd(getWidth(), getHeight(), !popup.isAbove(), getHeight() / 2.0, stroke / 2.0));
        g.dispose();
    }
}
