package it.niccolo.catalogo.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.concurrent.ThreadLocalRandom;

/** Solid color palette and open-font selection used by the Swing screens. */
public final class UiTheme {
    public static final Color SPACE_INDIGO = new Color(0x2B2D42);
    public static final Color DUSK_BLUE = new Color(0x325D76);
    public static final Color HONEYDEW = new Color(0xF0FFF0);
    public static final Color ERROR_RED = new Color(0xFF6B6B);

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
