package it.niccolo.catalogo.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Narrow, unobtrusive scrollbar consistent with the catalog palette. */
final class UiScrollBar extends BasicScrollBarUI {
    static void style(JScrollPane scroll) {
        JScrollBar bar = scroll.getVerticalScrollBar();
        bar.setUI(new UiScrollBar());
        bar.setPreferredSize(new Dimension(9, 0));
        bar.setOpaque(false);
    }
    @Override protected JButton createDecreaseButton(int orientation) { return emptyButton(); }
    @Override protected JButton createIncreaseButton(int orientation) { return emptyButton(); }
    private JButton emptyButton() {
        JButton button = new JButton(); Dimension zero = new Dimension(0,0);
        button.setMinimumSize(zero); button.setPreferredSize(zero); button.setMaximumSize(zero);
        return button;
    }
    @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }
    @Override protected void paintThumb(Graphics graphics, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(UiTheme.OUTLINE);
        g.fillRoundRect(r.x+2, r.y+2, Math.max(2,r.width-4), Math.max(2,r.height-4), 8, 8);
        g.dispose();
    }
}
