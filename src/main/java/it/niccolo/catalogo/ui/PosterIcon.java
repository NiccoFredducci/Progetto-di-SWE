package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.domain.CatalogMedia;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.Icon;

/** Vertical cover: centered crop for an image, or a stable color with fitted title. */
final class PosterIcon implements Icon {
    private final int width;
    private final int height;
    private final String title;
    private final Color color;
    private final BufferedImage image;

    PosterIcon(CatalogMedia media, int width) {
        this.width = width;
        this.height = width * 4 / 3;
        this.title = media.title();
        color = UiTheme.colorFromHex(media.coverColorHex(), UiTheme.colorFromHex(UiTheme.fallbackAvatarColor(media.id().toString()), UiTheme.DUSK_BLUE));
        BufferedImage loaded = null;
        if (media.coverPath() != null) {
            try { loaded = ImageIO.read(media.coverPath().toFile()); }
            catch (IOException | RuntimeException ignored) { /* unavailable cover: use placeholder */ }
        }
        image = loaded;
    }

    @Override public int getIconWidth() { return width; }
    @Override public int getIconHeight() { return height; }

    @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create(x, y, width, height);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int arc = UiMetrics.CATALOG_CARD_CORNER_RADIUS * 2;
        g.clip(new RoundRectangle2D.Double(0.5, 0.5, width - 2.0, height - 2.0, arc, arc));
        g.setColor(color);
        g.fillRect(0, 0, width, height);
        if (image != null) {
            double scale = Math.max((double) width / image.getWidth(), (double) height / image.getHeight());
            int w = (int) Math.ceil(image.getWidth() * scale);
            int h = (int) Math.ceil(image.getHeight() * scale);
            g.drawImage(image, (width - w) / 2, (height - h) / 2, w, h, null);
        } else {
            paintTitle(g);
        }
        g.dispose();
    }

    private void paintTitle(Graphics2D g) {
        int padding = UiMetrics.CARD_PADDING_HORIZONTAL;
        float available = Math.max(1, width - 2 * padding);
        List<TextLayout> lines = List.of();
        float total = 0;
        for (int size = Math.max(14, width / 7); size >= 1; size--) {
            AttributedString text = new AttributedString(title);
            text.addAttribute(TextAttribute.FONT, UiTheme.font(size, Font.BOLD));
            var iterator = text.getIterator();
            LineBreakMeasurer measurer = new LineBreakMeasurer(iterator, g.getFontRenderContext());
            lines = new ArrayList<>();
            total = 0;
            while (measurer.getPosition() < iterator.getEndIndex()) {
                TextLayout line = measurer.nextLayout(available);
                lines.add(line);
                total += line.getAscent() + line.getDescent() + line.getLeading();
            }
            if (total <= height - 2 * padding) break;
        }
        g.setColor(UiTheme.contrastingText(color));
        float y = (height - total) / 2;
        for (TextLayout line : lines) {
            y += line.getAscent();
            line.draw(g, (width - line.getAdvance()) / 2, y);
            y += line.getDescent() + line.getLeading();
        }
    }
}
