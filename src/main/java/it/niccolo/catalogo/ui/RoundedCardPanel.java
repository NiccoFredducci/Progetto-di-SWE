package it.niccolo.catalogo.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

final class RoundedCardPanel extends JPanel {
    private final int radius;

    RoundedCardPanel(int radius) {
        this.radius = radius;
        setOpaque(false);
        setBorder(new UiRoundedBorder(UiTheme.HONEYDEW, 1, radius,
                UiMetrics.CARD_PADDING_VERTICAL, UiMetrics.CARD_PADDING_HORIZONTAL));
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(UiTheme.surfacePaint(getHeight()));
        int diameter = radius * 2;
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
        g.dispose();
        super.paintComponent(graphics);
    }
}
