package it.niccolo.catalogo.ui;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import javax.swing.JViewport;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.BorderFactory;

/** A scroll viewport with fades confined to its extra, padded edge regions. */
final class FadeViewport extends JViewport {
    private final boolean horizontal;
    private final int thickness;
    private final Color edgeColor;
    private final boolean padded;

    FadeViewport(boolean horizontal, int thickness) {
        this(horizontal, thickness, UiTheme.SPACE_INDIGO, true);
    }

    private FadeViewport(boolean horizontal, int thickness, Color edgeColor, boolean padded) {
        this.horizontal = horizontal;
        this.thickness = thickness;
        this.edgeColor = edgeColor;
        this.padded = padded;
        setOpaque(false);
        setScrollMode(SIMPLE_SCROLL_MODE);
        addChangeListener(event -> repaint());
    }

    static JScrollPane scrollPane(JComponent view, boolean horizontal, Color edgeColor, int thickness) {
        JScrollPane scroll = new JScrollPane(horizontal ? JScrollPane.VERTICAL_SCROLLBAR_NEVER
                : JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, horizontal ? JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
                : JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        installOn(scroll, view, horizontal, edgeColor, thickness);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        return scroll;
    }

    static void installOn(JScrollPane scroll, JComponent view, boolean horizontal, Color edgeColor, int thickness) {
        FadeViewport viewport = new FadeViewport(horizontal, thickness, edgeColor, false);
        viewport.setView(view);
        scroll.setViewport(viewport);
        scroll.setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        UiScrollBar.style(scroll);
    }

    int position() { return horizontal ? getViewPosition().x : getViewPosition().y; }
    int maximum() {
        return Math.max(0, horizontal ? getViewSize().width - getExtentSize().width
                : getViewSize().height - getExtentSize().height);
    }

    void moveTo(int position) {
        int bounded = Math.min(maximum(), Math.max(0, position));
        Point current = getViewPosition();
        if (horizontal) current.x = bounded; else current.y = bounded;
        setViewPosition(current);
    }

    void moveBy(int distance) { moveTo(position() + distance); }

    @Override public void scrollRectToVisible(Rectangle rectangle) {
        // Keep a focused card outside the faded area, not merely inside the viewport.
        Rectangle expanded = new Rectangle(rectangle);
        if (padded) {
            if (horizontal) expanded.grow(thickness, 0); else expanded.grow(0, thickness);
        }
        super.scrollRectToVisible(expanded);
    }

    @Override public void paint(Graphics graphics) {
        super.paint(graphics);
        if (maximum() == 0 || thickness <= 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        Color solid = edgeColor;
        Color transparent = new Color(solid.getRed(), solid.getGreen(), solid.getBlue(), 0);
        int size = Math.min(thickness, (horizontal ? getWidth() : getHeight()) / 2);
        if (size > 0) {
            if (horizontal) {
                if (position() > 0) {
                    g.setPaint(new GradientPaint(0, 0, solid, size, 0, transparent));
                    g.fillRect(0, 0, size, getHeight());
                }
                if (position() < maximum()) {
                    g.setPaint(new GradientPaint(getWidth() - size, 0, transparent, getWidth(), 0, solid));
                    g.fillRect(getWidth() - size, 0, size, getHeight());
                }
            } else {
                if (position() > 0) {
                    g.setPaint(new GradientPaint(0, 0, solid, 0, size, transparent));
                    g.fillRect(0, 0, getWidth(), size);
                }
                if (position() < maximum()) {
                    g.setPaint(new GradientPaint(0, getHeight() - size, transparent, 0, getHeight(), solid));
                    g.fillRect(0, getHeight() - size, getWidth(), size);
                }
            }
        }
        g.dispose();
    }
}
