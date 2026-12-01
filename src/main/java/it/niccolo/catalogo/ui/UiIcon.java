package it.niccolo.catalogo.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import javax.swing.Icon;

/** Small vector icons: their appearance does not depend on installed font glyphs. */
final class UiIcon implements Icon {
    enum Shape { BACK, PROFILE, SEARCH, CLAPPER, DIRECTOR }

    private final Shape shape;
    private final int size;
    private final Color color;

    private UiIcon(Shape shape, int size, Color color) {
        this.shape = shape;
        this.size = size;
        this.color = color;
    }

    static UiIcon back() { return new UiIcon(Shape.BACK, 20, UiTheme.HONEYDEW); }
    static UiIcon profile() { return new UiIcon(Shape.PROFILE, 20, UiTheme.HONEYDEW); }
    static UiIcon search() { return search(UiTheme.HONEYDEW); }
    static UiIcon search(Color color) { return new UiIcon(Shape.SEARCH, 22, color); }
    static UiIcon clapper() { return new UiIcon(Shape.CLAPPER, 26, UiTheme.HONEYDEW); }
    static UiIcon director() { return new UiIcon(Shape.DIRECTOR, 24, UiTheme.HONEYDEW); }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.setStroke(new BasicStroke(Math.max(1.6f, size / 11f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (shape) {
            case BACK -> {
                g.drawLine(size - 3, size / 2, 4, size / 2);
                g.drawLine(4, size / 2, size / 2, 4);
                g.drawLine(4, size / 2, size / 2, size - 4);
            }
            case PROFILE -> {
                g.drawOval(size / 3, 2, size / 3, size / 3);
                g.draw(new Arc2D.Double(2, size / 2, size - 4, size / 2, 0, 180, Arc2D.OPEN));
            }
            case SEARCH -> {
                int lens = (int) (size * 0.62);
                g.drawOval(1, 1, lens, lens);
                g.drawLine(lens - 1, lens - 1, size - 2, size - 2);
            }
            case CLAPPER -> {
                int topHeight = size / 3;
                g.drawRect(2, topHeight, size - 4, size - topHeight - 3);
                g.drawLine(2, topHeight - 1, size - 3, topHeight - 1);
                g.drawLine(2, topHeight - 1, 5, 2);
                g.drawLine(5, 2, size - 3, 2);
                g.drawLine(size - 3, 2, size - 5, topHeight - 1);
                g.drawLine(size / 3, 3, size / 2, topHeight - 2);
                g.drawLine(size * 2 / 3, 3, size * 5 / 6, topHeight - 2);
            }
            case DIRECTOR -> {
                g.drawOval(size / 3, 1, size / 3, size / 3);
                g.draw(new Arc2D.Double(2, size / 2, size - 4, size / 2 - 1, 0, 180, Arc2D.OPEN));
                int boardY = size / 3;
                g.drawLine(size / 5, boardY + 1, size * 4 / 5, boardY + 1);
                g.drawLine(size / 4, boardY - 3, size * 3 / 4, boardY - 3);
                g.drawLine(size / 4, boardY - 3, size / 3, boardY + 1);
                g.drawLine(size / 2, boardY - 3, size * 7 / 12, boardY + 1);
                g.drawLine(size * 3 / 4, boardY - 3, size * 5 / 6, boardY + 1);
            }
        }
        g.dispose();
    }
}
