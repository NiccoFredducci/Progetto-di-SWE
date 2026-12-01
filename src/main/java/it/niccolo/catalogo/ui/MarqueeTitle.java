package it.niccolo.catalogo.ui;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import javax.swing.JComponent;

/** Single-line film title; long titles continuously scroll within their own bounds. */
final class MarqueeTitle extends JComponent {
    private final String title;
    private final long started = System.nanoTime();

    MarqueeTitle(String title) {
        this.title = title;
        setFont(UiTheme.font(15, Font.PLAIN));
        setForeground(UiTheme.HONEYDEW);
        setPreferredSize(new Dimension(UiMetrics.CATALOG_CARD_WIDTH, 25));
        setMinimumSize(getPreferredSize());
        setMaximumSize(getPreferredSize());
        setToolTipText(title);
    }

    void animate() {
        if (isShowing() && getFontMetrics(getFont()).stringWidth(title) > getWidth()) repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setFont(getFont());
        g.setColor(getForeground());
        var metrics = g.getFontMetrics();
        int textWidth = metrics.stringWidth(title);
        int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        if (textWidth <= getWidth()) {
            g.drawString(title, (getWidth() - textWidth) / 2, y);
        } else {
            int period = textWidth + 40;
            int offset = (int) (Math.max(0, (System.nanoTime() - started) / 1_000_000L - 900) / 24 % period);
            g.drawString(title, -offset, y);
            g.drawString(title, period - offset, y);
        }
    }
}
