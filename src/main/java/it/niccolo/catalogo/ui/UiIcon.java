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
    enum Shape { BACK, PROFILE, SEARCH, CLAPPER, DIRECTOR, CLOSE, HEART, HEART_FILLED, EDIT, PLAY, MINUS, SETTINGS, EXIT, GENRE }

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
    static UiIcon close(Color color) { return new UiIcon(Shape.CLOSE, 18, color); }
    static UiIcon heart(boolean filled) { return new UiIcon(filled ? Shape.HEART_FILLED : Shape.HEART, 22, UiTheme.HONEYDEW); }
    static UiIcon edit() { return new UiIcon(Shape.EDIT, 20, UiTheme.HONEYDEW); }
    static UiIcon play() { return new UiIcon(Shape.PLAY, 22, UiTheme.HONEYDEW); }
    static UiIcon settings() { return new UiIcon(Shape.SETTINGS, 24, UiTheme.HONEYDEW); }
    static UiIcon exit() { return new UiIcon(Shape.EXIT, 24, UiTheme.HONEYDEW); }
    static UiIcon genre() { return new UiIcon(Shape.GENRE, 24, UiTheme.HONEYDEW); }
    static UiIcon minus() { return new UiIcon(Shape.MINUS, 18, UiTheme.HONEYDEW); }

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
            case SETTINGS -> {
                int c = size / 2;
                g.drawOval(5, 5, size - 10, size - 10);
                g.drawOval(c - 3, c - 3, 6, 6);
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4;
                    g.drawLine(c + (int)(7*Math.cos(angle)), c + (int)(7*Math.sin(angle)),
                            c + (int)(10*Math.cos(angle)), c + (int)(10*Math.sin(angle)));
                }
            }
            case EXIT -> {
                g.drawLine(4, 3, 4, size - 3); g.drawLine(4, 3, 13, 3); g.drawLine(4, size - 3, 13, size - 3);
                g.drawLine(9, size/2, size-3, size/2); g.drawLine(size-8, size/2-5, size-3, size/2); g.drawLine(size-8, size/2+5, size-3, size/2);
            }
            case GENRE -> {
                for (int row = 0; row < 3; row++) {
                    int rowY = 4 + row * 8;
                    g.fillOval(3, rowY-1, 3, 3); g.drawLine(9, rowY, size-3, rowY);
                }
            }
            case MINUS -> g.drawLine(4, size / 2, size - 4, size / 2);
            case PLAY -> g.fillPolygon(new int[]{6, 6, size - 3}, new int[]{3, size - 3, size / 2}, 3);
            case CLOSE -> {
                g.drawLine(4, 4, size - 4, size - 4);
                g.drawLine(size - 4, 4, 4, size - 4);
            }
            case HEART, HEART_FILLED -> {
                java.awt.geom.Path2D heart = new java.awt.geom.Path2D.Double();
                heart.moveTo(size / 2.0, size - 3);
                heart.curveTo(-4, size / 2.0, 3, -3, size / 2.0, 6);
                heart.curveTo(size - 3, -3, size + 4, size / 2.0, size / 2.0, size - 3);
                if (shape == Shape.HEART_FILLED) g.fill(heart); else g.draw(heart);
            }
            case EDIT -> {
                java.awt.geom.Path2D pencil = new java.awt.geom.Path2D.Double();
                pencil.moveTo(3, size - 3);
                pencil.lineTo(5, size - 9);
                pencil.lineTo(size - 7, 2);
                pencil.lineTo(size - 2, 7);
                pencil.lineTo(9, size - 5);
                pencil.closePath();
                g.draw(pencil);
                g.drawLine(size - 10, 5, size - 5, 10);
            }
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
