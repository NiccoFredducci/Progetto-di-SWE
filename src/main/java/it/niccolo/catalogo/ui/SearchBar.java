package it.niccolo.catalogo.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.util.function.Consumer;

/** Search input with its icon contained inside a single pill-shaped control. */
final class SearchBar extends JPanel {
    private final RoundedTextField field;
    private boolean highlighted;

    SearchBar(String placeholder, Consumer<String> onChange) {
        super(new BorderLayout(8, 0));
        setOpaque(false);
        setBackground(UiTheme.HONEYDEW);
        setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));
        setPreferredSize(new Dimension(420, 48));

        JLabel lens = new JLabel(UiIcon.search(UiTheme.SPACE_INDIGO), SwingConstants.CENTER);
        lens.setPreferredSize(new Dimension(24, 24));
        add(lens, BorderLayout.WEST);

        field = new RoundedTextField("", true);
        field.setPlaceholder(placeholder);
        field.setForeground(UiTheme.SPACE_INDIGO);
        field.setCaretColor(UiTheme.SPACE_INDIGO);
        field.setFont(UiTheme.font(15, java.awt.Font.PLAIN));
        field.setBackground(UiTheme.HONEYDEW);
        field.getAccessibleContext().setAccessibleName("Cerca film per titolo, autore o descrizione");
        add(field, BorderLayout.CENTER);
        FlatButton clear = FlatButton.circle(UiIcon.close(Color.BLACK));
        clear.setBackground(UiTheme.HONEYDEW);
        clear.setOutlineColor(Color.BLACK);
        clear.setOutlineOnlyWhenHighlighted(true);
        clear.setHighlightOutlineColor(UiTheme.FIELD_FOCUS);
        clear.getAccessibleContext().setAccessibleName("Svuota ricerca");
        clear.setToolTipText("Svuota ricerca");
        clear.addActionListener(event -> field.setText(""));
        JPanel clearSlot = new JPanel(new java.awt.GridBagLayout());
        clearSlot.setOpaque(false);
        clearSlot.add(clear);
        add(clearSlot, BorderLayout.EAST);
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { changed(); }
            @Override public void removeUpdate(DocumentEvent event) { changed(); }
            @Override public void changedUpdate(DocumentEvent event) { changed(); }
            private void changed() { onChange.accept(field.getText()); }
        });
    }

    RoundedTextField searchField() {
        return field;
    }

    void setHighlighted(boolean highlighted) {
        if (this.highlighted == highlighted) return;
        this.highlighted = highlighted;
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int diameter = Math.min(UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS * 2,
                Math.min(getWidth(), getHeight()));
        g.setColor(getBackground());
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, diameter, diameter);
        g.setColor(highlighted ? UiTheme.FIELD_FOCUS : UiTheme.FIELD_OUTLINE);
        UiGraphics.drawRoundedOutline(g, 0, 0, getWidth(), getHeight(),
                UiMetrics.BUTTON_AND_SEARCH_CORNER_RADIUS, highlighted ? 3 : 1);
        g.dispose();
        super.paintComponent(graphics);
    }
}
