package it.niccolo.catalogo.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.geom.Ellipse2D;
import java.awt.BasicStroke;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JComponent;

/** Circular profile/author image with an initials placeholder. */
final class AvatarView extends JComponent {
    private static final int DEFAULT_SIZE = 120;
    private String label;
    private Color placeholderColor;
    private BufferedImage image;

    AvatarView(String label, Color placeholderColor, Path photoPath, int size) {
        this.label = label == null ? "?" : label;
        this.placeholderColor = placeholderColor;
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setOpaque(false);
        setPhotoPath(photoPath);
    }

    AvatarView(String label, Color placeholderColor, Path photoPath) {
        this(label, placeholderColor, photoPath, DEFAULT_SIZE);
    }

    void setPlaceholder(String newLabel, Color newColor) {
        label = newLabel == null ? "?" : newLabel;
        placeholderColor = newColor;
        image = null;
        repaint();
    }

    void setPhotoPath(Path photoPath) {
        image = null;
        if (photoPath != null) {
            try {
                image = ImageIO.read(photoPath.toFile());
            } catch (IOException | RuntimeException ignored) {
                image = null;
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int side = Math.min(getWidth(), getHeight()) - 1;
        if (side <= 0) { g.dispose(); return; }
        double x = (getWidth() - 1 - side) / 2.0;
        double y = (getHeight() - 1 - side) / 2.0;
        java.awt.Shape clip = g.getClip();
        g.clip(new Ellipse2D.Double(x, y, side, side));
        g.setColor(placeholderColor);
        g.fill(new Ellipse2D.Double(x, y, side, side));
        if (image != null) {
            double scale = Math.max((double) side / image.getWidth(), (double) side / image.getHeight());
            int scaledWidth = (int) Math.ceil(image.getWidth() * scale);
            int scaledHeight = (int) Math.ceil(image.getHeight() * scale);
            g.drawImage(image, (int) Math.round(x + (side - scaledWidth) / 2.0),
                    (int) Math.round(y + (side - scaledHeight) / 2.0),
                    scaledWidth, scaledHeight, null);
        } else {
            g.setColor(UiTheme.contrastingText(placeholderColor));
            g.setFont(UiTheme.font(Math.max(20, side * 0.36f), java.awt.Font.BOLD));
            FontMetrics metrics = g.getFontMetrics();
            String visible = label.length() > 2 ? label.substring(0, 2) : label;
            int textWidth = metrics.stringWidth(visible);
            int textX = (int) Math.round(x + (side - textWidth) / 2.0);
            int textY = (int) Math.round(y + (side - metrics.getHeight()) / 2.0) + metrics.getAscent();
            g.drawString(visible, textX, textY);
        }
        g.setClip(clip);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(UiMetrics.AVATAR_OUTLINE_THICKNESS));
        double inset = UiMetrics.AVATAR_OUTLINE_THICKNESS / 2.0;
        double outlineSide = Math.max(0, side - UiMetrics.AVATAR_OUTLINE_THICKNESS);
        g.draw(new Ellipse2D.Double(x + inset, y + inset, outlineSide, outlineSide));
        g.dispose();
    }
}
