package it.niccolo.catalogo.ui;

import javax.swing.JButton;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

final class FlatButton extends JButton {
    private java.awt.Color outlineColor = UiTheme.HONEYDEW;
    private java.awt.Color highlightOutlineColor = UiTheme.ACCENT;
    private boolean outlineOnlyWhenHighlighted;
    FlatButton(String text) {
        super(text);
        setUI(new javax.swing.plaf.basic.BasicButtonUI());
        setFont(UiTheme.font(14, java.awt.Font.PLAIN));
        setForeground(UiTheme.HONEYDEW);
        setBackground(UiTheme.DUSK_BLUE);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setBorder(new UiRoundedBorder(UiTheme.HONEYDEW, 1, UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS,
                UiMetrics.BUTTON_PADDING_VERTICAL, UiMetrics.BUTTON_PADDING_HORIZONTAL));
        setMargin(new java.awt.Insets(0, 0, 0, 0));
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** Reserve enough space for every label of a state-dependent button. */
    void reserveLabelSpace(String... labels) {
        String current = getText();
        java.awt.Dimension size = getPreferredSize();
        for (String label : labels) {
            setText(label);
            java.awt.Dimension candidate = getPreferredSize();
            size.width = Math.max(size.width, candidate.width);
            size.height = Math.max(size.height, candidate.height);
        }
        setText(current);
        for (String label : labels) size.width = Math.max(size.width, getFontMetrics(getFont()).stringWidth(label) + getInsets().left + getInsets().right + 12);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
    }

    void setOutlineColor(java.awt.Color color) {
        outlineColor = color;
        repaint();
    }

    void setHighlightOutlineColor(java.awt.Color color) {
        highlightOutlineColor = color;
        repaint();
    }

    static FlatButton circle(javax.swing.Icon icon) { return circle(icon, UiMetrics.ICON_BUTTON_SIZE); }

    static FlatButton circle(javax.swing.Icon icon, int size) {
        FlatButton button = new FlatButton("");
        button.setIcon(icon);
        var dimensions = new java.awt.Dimension(size, size);
        button.setPreferredSize(dimensions);
        button.setMinimumSize(dimensions);
        button.setMaximumSize(dimensions);
        button.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        return button;
    }

    void setOutlineOnlyWhenHighlighted(boolean value) {
        outlineOnlyWhenHighlighted = value;
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int diameter = Math.min(UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS * 2,
                Math.min(getWidth(), getHeight()));
                if (getModel().isPressed() && !outlineOnlyWhenHighlighted) g.setColor(UiTheme.SPACE_INDIGO);
        else if (UiTheme.DUSK_BLUE.equals(getBackground())) g.setPaint(UiTheme.surfacePaint(getHeight()));
        else g.setColor(getBackground());
        FormPopupMenu popup = FormPopupMenu.attachedTo(this);
        if (popup == null) g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
        else {
            g.setColor(getBackground());
            g.fill(UiGraphics.pillEnd(getWidth(), getHeight(), !popup.isAbove(), diameter / 2.0, 0));
        }
        g.dispose();
        super.paintComponent(graphics);
    }

    @Override protected void paintBorder(Graphics graphics) {
        boolean highlighted = UiKeyboardNavigation.isHighlighted(this);
        if (outlineOnlyWhenHighlighted && !highlighted) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(highlighted ? highlightOutlineColor : outlineColor);
        int stroke = highlighted ? 3 : 1;
        FormPopupMenu popup = FormPopupMenu.attachedTo(this);
        if (popup == null) {
            UiGraphics.drawRoundedOutline(g, 0, 0, getWidth(), getHeight(),
                    UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS, stroke);
        } else {
            g.setStroke(new java.awt.BasicStroke(stroke));
            g.draw(UiGraphics.pillEnd(getWidth(), getHeight(), !popup.isAbove(), getHeight() / 2.0, stroke / 2.0));
        }
        g.dispose();
    }
}
