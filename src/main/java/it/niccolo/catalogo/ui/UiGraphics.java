package it.niccolo.catalogo.ui;

import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/** Shared Java2D geometry for consistent rounded control outlines. */
final class UiGraphics {
    private UiGraphics() { }

    static void drawRoundedOutline(Graphics2D graphics, int x, int y, int width, int height,
                                   int radius, float thickness) {
        double inset = thickness / 2.0;
        double outlineWidth = Math.max(0, width - thickness - 1);
        double outlineHeight = Math.max(0, height - thickness - 1);
        double arc = Math.min(radius * 2.0, Math.min(outlineWidth, outlineHeight));
        graphics.setStroke(new java.awt.BasicStroke(thickness));
        graphics.draw(new RoundRectangle2D.Double(x + inset, y + inset,
                outlineWidth, outlineHeight, arc, arc));
    }
}
