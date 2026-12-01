package it.niccolo.catalogo.ui;

import org.junit.jupiter.api.Test;
import java.awt.Color;
import static org.junit.jupiter.api.Assertions.*;

class UiThemeTest {
    @Test void contrastoTestiEControlli() {
        assertTrue(UiTheme.contrastRatio(UiTheme.HONEYDEW, UiTheme.SPACE_INDIGO) >= 4.5);
        assertTrue(UiTheme.contrastRatio(UiTheme.HONEYDEW, UiTheme.SURFACE_HIGHLIGHT) >= 4.5);
        assertTrue(UiTheme.contrastRatio(UiTheme.ACCENT, UiTheme.DUSK_BLUE) >= 3);
        for (int i=0; i<360; i++) {
            Color color = Color.getHSBColor(i / 360f, .72f, .92f);
            assertTrue(UiTheme.contrastRatio(UiTheme.contrastingText(color),color) >= 4.5);
        }
    }
    @Test void etichettaVariabileNonCambiaDimensione() throws Exception {
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            FlatButton button = new FlatButton("Rimuovi");
            button.reserveLabelSpace("Rimuovi", "Cambia colore");
            var size = button.getPreferredSize();
            button.setText("Cambia colore");
            assertEquals(size, button.getPreferredSize());
            assertTrue(size.width >= button.getFontMetrics(button.getFont()).stringWidth(button.getText()) + button.getInsets().left + button.getInsets().right);
        });
    }
    @Test void formatoTempoVideo() {
        assertEquals("00:00", FilmPlayerDialog.format(0));
        assertEquals("01:05", FilmPlayerDialog.format(65.9));
        assertEquals("1:01:01", FilmPlayerDialog.format(3661));
    }
}
