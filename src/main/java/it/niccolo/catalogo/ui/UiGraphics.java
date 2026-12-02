package it.niccolo.catalogo.ui;

import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.Path2D;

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

    /** The path stays open on the edge shared with an attached menu. */
    static Path2D pillEnd(int width, int height, boolean roundTop, double radius, double inset) {
        double right = width - 1 - inset;
        double bottom = height - 1 - inset;
        double round = Math.max(0, Math.min(radius, Math.min((right - inset) / 2, bottom - inset)));
        Path2D path = new Path2D.Double();
        path.moveTo(inset, height);
        path.lineTo(inset, inset + round);
        path.quadTo(inset, inset, inset + round, inset);
        path.lineTo(right - round, inset);
        path.quadTo(right, inset, right, inset + round);
        path.lineTo(right, height);
        if (!roundTop) path.transform(new java.awt.geom.AffineTransform(1, 0, 0, -1, 0, height - 1));
        return path;
    }
}
