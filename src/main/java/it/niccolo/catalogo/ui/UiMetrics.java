package it.niccolo.catalogo.ui;

/** Shared layout measurements, kept together for visual tuning. */
public final class UiMetrics {
    public static final int PAGE_MARGIN = 32;
    public static final int PAGE_PADDING = 24;
    public static final int BUTTON_MARGIN = 6;
    public static final int BUTTON_PADDING_VERTICAL = 10;
    public static final int BUTTON_PADDING_HORIZONTAL = 16;
    public static final int FILM_DETAILS_CARD_PADDING = 32;
    /** Black circular outline around profile/author portraits, matching the focus stroke width. */
    public static final int AVATAR_OUTLINE_THICKNESS = 3;
    public static final int CATALOG_CARD_CORNER_RADIUS = 12;
    /** Large radius is clamped to each component's height, producing a pill. */
    public static final int BUTTON_AND_SEARCH_CORNER_RADIUS = 999;
    public static final int ICON_BUTTON_SIZE = 42;
    public static final int CATALOG_MENU_SIZE = 48;
    public static final int BUTTON_REFERENCE_RADIUS = 24;
    public static final int FORM_FIELD_CORNER_RADIUS = 16;
    public static final int FILM_SELECTION_CORNER_RADIUS = 18;
    public static final int FILM_DETAILS_CORNER_RADIUS = 2 * BUTTON_REFERENCE_RADIUS;
    public static final int CATALOG_CARD_WIDTH = 180;
    public static final int CATALOG_PAGE_WIDTH = 1024;
    public static final int CATALOG_HORIZONTAL_FADE = 24;
    public static final int CATALOG_VERTICAL_FADE = 20;
    public static final int CATALOG_DRAG_THRESHOLD = 6;
    public static final int SECTION_DELETE_BUTTON_SIZE = 32;
    public static final int CATALOG_CARD_HEIGHT = 240;
    public static final int CARD_PADDING_VERTICAL = 12;
    public static final int CARD_PADDING_HORIZONTAL = 12;
    public static final int DESCRIPTION_FIELD_HEIGHT = 112;

    private UiMetrics() { }
}
