package it.niccolo.catalogo.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.ThreadLocalRandom;

/** Dark palette and contrast-aware surfaces and open-font selection used by the Swing screens. */
public final class UiTheme {
    public static final Color SPACE_INDIGO = new Color(0x192536);
    public static final Color DUSK_BLUE = new Color(0x29465B);
    public static final Color HONEYDEW = new Color(0xF0F6FA);
    public static final Color ERROR_RED = new Color(0xFF8F92);

    public static final Color SURFACE_HIGHLIGHT = new Color(0x35586B);
    public static final Color ACCENT = new Color(0x93E0D3);
    public static final Color OUTLINE = new Color(0x829BAE);
    static final Color FIELD_OUTLINE = new Color(0x667F94);
    static final Color FIELD_FOCUS = new Color(0x14736C);

    /** Keep gradients shallow so foreground contrast remains consistent. */
    static java.awt.Paint surfacePaint(int height) {
        return new java.awt.GradientPaint(0, 0, SURFACE_HIGHLIGHT, 0, Math.max(height, 1), DUSK_BLUE);
    }

    static Color contrastingText(Color background) {
        return contrastRatio(Color.WHITE, background) >= contrastRatio(Color.BLACK, background)
                ? Color.WHITE : Color.BLACK;
    }

    static double contrastRatio(Color first, Color second) {
        double a = luminance(first), b = luminance(second);
        return (Math.max(a, b) + .05) / (Math.min(a, b) + .05);
    }

    private static double luminance(Color color) {
        return .2126 * linear(color.getRed()) + .7152 * linear(color.getGreen()) + .0722 * linear(color.getBlue());
    }

    private static double linear(int value) {
        double v = value / 255.0;
        return v <= .04045 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4);
    }

    private static final String FONT_FAMILY = findFont("Lato") ? "Lato" : Font.SANS_SERIF;

    private UiTheme() { }

    public static Font font(float size, int style) {
        return new Font(FONT_FAMILY, style, Math.round(size));
    }

    public static String randomAvatarColorHex() {
        float hue = ThreadLocalRandom.current().nextFloat();
        Color color = Color.getHSBColor(hue, 0.72f, 0.92f);
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    public static Color colorFromHex(String value, Color fallback) {
        if (value == null || !value.matches("#[0-9A-Fa-f]{6}")) {
            return fallback;
        }
        return new Color(Integer.parseInt(value.substring(1), 16));
    }

    public static String fallbackAvatarColor(String identity) {
        int hash = identity == null ? 0 : identity.hashCode();
        float hue = Math.floorMod(hash, 360) / 360f;
        Color color = Color.getHSBColor(hue, 0.68f, 0.90f);
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    private static boolean findFont(String family) {
        try {
            for (String available : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) {
                if (available.equalsIgnoreCase(family)) {
                    return true;
                }
            }
        } catch (RuntimeException ignored) {
            // Keep the UI usable if the local font inventory cannot be queried.
        }
        return false;
    }
}
