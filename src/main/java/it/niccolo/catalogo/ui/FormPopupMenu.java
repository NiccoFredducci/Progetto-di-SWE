package it.niccolo.catalogo.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicMenuItemUI;
import javax.swing.plaf.basic.BasicPopupMenuUI;

/** Textual selection menus remain distinct from the icon-only catalog actions. */
final class FormPopupMenu extends JPopupMenu {
    FormPopupMenu() {
        setUI(new BasicPopupMenuUI());
        setBackground(UiTheme.DUSK_BLUE);
        setOpaque(true);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.OUTLINE),
                BorderFactory.createEmptyBorder(3, 3, 3, 3)));
    }

    static JMenuItem item(String label) {
        JMenuItem item = new JMenuItem(label);
        item.setUI(new BasicMenuItemUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                selectionBackground = UiTheme.SURFACE_HIGHLIGHT;
                selectionForeground = UiTheme.HONEYDEW;
                disabledForeground = UiTheme.OUTLINE;
            }
        });
        item.setOpaque(true);
        item.setBackground(UiTheme.DUSK_BLUE);
        item.setForeground(UiTheme.HONEYDEW);
        item.setFont(UiTheme.font(14,Font.PLAIN));
        item.setBorder(BorderFactory.createEmptyBorder(6,10,6,10));
        return item;
    }

    void openBelowOrAbove(JComponent anchor) {
        setPreferredSize(null);
        Dimension size = getPreferredSize();
        setPreferredSize(new Dimension(Math.max(anchor.getWidth(), size.width), size.height));
        JRootPane root = SwingUtilities.getRootPane(anchor);
        int y = anchor.getHeight();
        if (root != null) {
            Point location = SwingUtilities.convertPoint(anchor, 0, 0, root);
            if (location.y + y + size.height > root.getHeight() && location.y >= size.height) y = -size.height;
        }
        show(anchor, 0, y);
    }
}
