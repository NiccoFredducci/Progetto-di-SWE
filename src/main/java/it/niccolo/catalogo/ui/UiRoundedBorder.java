package it.niccolo.catalogo.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.border.AbstractBorder;

/** Border with a radius supplied by the shared UI metrics. */
final class UiRoundedBorder extends AbstractBorder {
    private final Color color;
    private final int thickness;
    private final int radius;
    private final Insets insets;

    UiRoundedBorder(Color color, int thickness, int radius, int verticalPadding, int horizontalPadding) {
        this.color = color;
        this.thickness = thickness;
        this.radius = radius;
        // Reserve the maximum focus stroke at all times, so changing its weight
        // never changes the component's content size or shifts the layout.
        this.insets = new Insets(verticalPadding + 3, horizontalPadding + 3,
                verticalPadding + 3, horizontalPadding + 3);
    }

    @Override public Insets getBorderInsets(Component component) {
        return (Insets) insets.clone();
    }

    @Override public Insets getBorderInsets(Component component, Insets target) {
        target.set(insets.top, insets.left, insets.bottom, insets.right);
        return target;
    }

    @Override public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        UiGraphics.drawRoundedOutline(g, x, y, width, height, radius, thickness);
        g.dispose();
    }
}
