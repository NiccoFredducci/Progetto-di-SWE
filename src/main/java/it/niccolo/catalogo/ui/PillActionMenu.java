package it.niccolo.catalogo.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicMenuItemUI;

/** Icon-only vertical menu, drawn as a continuation of its circular trigger. */
final class PillActionMenu extends JPopupMenu {
    private final int diameter;

    PillActionMenu(FlatButton anchor) {
        diameter = anchor.getPreferredSize().width;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        setLightWeightPopupEnabled(true);
        addAction(anchor.getIcon(), anchor.getToolTipText(), () -> setVisible(false));
    }

    void addAction(Icon icon, String name, Runnable action) {
        JMenuItem item = new JMenuItem(icon) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isArmed()) {
                    g.setColor(UiTheme.ACCENT);
                    UiGraphics.drawRoundedOutline(g, 4, 4, getWidth()-8, getHeight()-8, diameter, 2);
                }
                Icon symbol = getIcon();
                symbol.paintIcon(this, g, (getWidth()-symbol.getIconWidth())/2, (getHeight()-symbol.getIconHeight())/2);
                g.dispose();
            }
        };
        item.setUI(new BasicMenuItemUI());
        item.setOpaque(false);
        item.setBorder(BorderFactory.createEmptyBorder());
        item.setPreferredSize(new Dimension(diameter, diameter));
        item.setMinimumSize(item.getPreferredSize());
        item.setMaximumSize(item.getPreferredSize());
        item.setToolTipText(name);
        item.getAccessibleContext().setAccessibleName(name);
        item.addActionListener(event -> action.run());
        add(item);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(UiTheme.surfacePaint(getHeight()));
        g.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, diameter, diameter);
        g.setColor(UiTheme.ACCENT);
        UiGraphics.drawRoundedOutline(g, 0, 0, getWidth(), getHeight(), diameter, 1);
        g.dispose();
    }

    void open(FlatButton anchor) {
        show(anchor, 0, 0);
    }
}
