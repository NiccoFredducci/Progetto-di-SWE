package it.niccolo.catalogo.ui;

import javax.swing.JButton;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

final class FlatButton extends JButton {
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

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int diameter = Math.min(UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS * 2,
                Math.min(getWidth(), getHeight()));
        g.setColor(getModel().isPressed() ? UiTheme.SPACE_INDIGO : getBackground());
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
        g.dispose();
        super.paintComponent(graphics);
    }

    @Override protected void paintBorder(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(UiTheme.HONEYDEW);
        UiGraphics.drawRoundedOutline(g, 0, 0, getWidth(), getHeight(),
                UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS,
                UiKeyboardNavigation.isHighlighted(this) ? 3 : 1);
        g.dispose();
    }
}
