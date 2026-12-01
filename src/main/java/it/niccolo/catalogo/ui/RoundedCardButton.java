package it.niccolo.catalogo.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;

final class RoundedCardButton extends JButton {
    private boolean highlighted;
    private javax.swing.Icon fullBleedIcon;

    RoundedCardButton() {
        setOpaque(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorder(new UiRoundedBorder(UiTheme.HONEYDEW, 1, UiMetrics.CATALOG_CARD_CORNER_RADIUS,
                UiMetrics.CARD_PADDING_VERTICAL, UiMetrics.CARD_PADDING_HORIZONTAL));
    }

    void setHighlighted(boolean highlighted) {
        if (this.highlighted == highlighted) return;
        this.highlighted = highlighted;
        setBorder(new UiRoundedBorder(highlighted ? UiTheme.ACCENT : UiTheme.HONEYDEW, highlighted ? 3 : 1,
                UiMetrics.CATALOG_CARD_CORNER_RADIUS, fullBleedIcon == null ? UiMetrics.CARD_PADDING_VERTICAL : 0,
                fullBleedIcon == null ? UiMetrics.CARD_PADDING_HORIZONTAL : 0));
    }

    void setFullBleedIcon(javax.swing.Icon icon) {
        fullBleedIcon = icon;
        setBorder(new UiRoundedBorder(highlighted ? UiTheme.ACCENT : UiTheme.HONEYDEW, highlighted ? 3 : 1,
                UiMetrics.CATALOG_CARD_CORNER_RADIUS, 0, 0));
        repaint();
    }

    boolean isFullBleed() { return fullBleedIcon != null; }

    @Override protected void paintComponent(Graphics graphics) {
        if (fullBleedIcon != null) {
            fullBleedIcon.paintIcon(this, graphics, 0, 0);
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int diameter = UiMetrics.CATALOG_CARD_CORNER_RADIUS * 2;
        g.setPaint(UiTheme.DUSK_BLUE.equals(getBackground()) ? UiTheme.surfacePaint(getHeight()) : getBackground());
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
        g.dispose();
        super.paintComponent(graphics);
    }
}
