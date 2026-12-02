package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

final class ProfileChooserPanel extends JPanel {
    private final CatalogService catalog;
    private final Consumer<CatalogProfile> createProfile;
    private final Consumer<CatalogProfile> selectProfile;
    private final ProfileRow row = new ProfileRow();
    private final List<JButton> items = new ArrayList<>();

    ProfileChooserPanel(CatalogService catalog, Consumer<CatalogProfile> createProfile,
                       Consumer<CatalogProfile> selectProfile) {
        this.catalog = catalog;
        this.createProfile = createProfile;
        this.selectProfile = selectProfile;
        setLayout(new BorderLayout());
        setBackground(UiTheme.SPACE_INDIGO);
        setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN,
                UiMetrics.PAGE_PADDING, UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_PADDING));

        JScrollPane scroll = FadeViewport.scrollPane(row, true, UiTheme.SPACE_INDIGO, UiMetrics.CATALOG_HORIZONTAL_FADE);
        scroll.getHorizontalScrollBar().setUnitIncrement(36);
        add(scroll, BorderLayout.CENTER);
        reloadProfiles();
    }

    private void reloadProfiles() {
        row.removeAll();
        items.clear();
        try {
            List<CatalogProfile> profiles = catalog.profiles();
            if (profiles.isEmpty()) {
                var empty = new javax.swing.JLabel("Nessun profilo. Premi + per crearne uno.", SwingConstants.CENTER);
                empty.setFont(UiTheme.font(15, Font.PLAIN));
                empty.setForeground(UiTheme.HONEYDEW);
                add(empty, BorderLayout.SOUTH);
            }
            for (CatalogProfile profile : profiles) {
                JButton button = profileButton(profile);
                items.add(button);
                row.add(button, row.constraints(items.size() - 1));
            }
            JButton add = addProfileButton();
            items.add(add);
            row.add(add, row.constraints(items.size() - 1));
            if (!items.isEmpty()) items.get(0).requestFocusInWindow();
            row.revalidate();
            row.repaint();
            UiKeyboardNavigation.install(this);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Impossibile leggere i profili", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JButton profileButton(CatalogProfile profile) {
        JButton button = new RoundedCardButton();
        button.setBackground(UiTheme.DUSK_BLUE);
        button.setPreferredSize(new Dimension(UiMetrics.CATALOG_CARD_WIDTH, UiMetrics.CATALOG_CARD_HEIGHT));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setLayout(new BoxLayout(button, BoxLayout.Y_AXIS));
        Color color = profileColor(profile);
        AvatarView avatar = new AvatarView(initials(profile.name()), color,
                profile.photoPath(), 126);
        avatar.setAlignmentX(Component.CENTER_ALIGNMENT);
        javax.swing.JLabel name = new javax.swing.JLabel(profile.name(), SwingConstants.CENTER);
        name.setForeground(UiTheme.HONEYDEW);
        name.setFont(UiTheme.font(15, Font.PLAIN));
        name.setAlignmentX(Component.CENTER_ALIGNMENT);
        name.setMaximumSize(new Dimension(172, 40));
        button.add(Box.createVerticalGlue());
        button.add(avatar);
        forwardMouseClick(avatar, button);
        button.add(Box.createVerticalStrut(12));
        button.add(name);
        forwardMouseClick(name, button);
        button.add(Box.createVerticalGlue());
        button.setToolTipText("Apri il catalogo con il profilo " + profile.name());
        button.getAccessibleContext().setAccessibleName("Profilo " + profile.name());
        button.addActionListener(event -> selectProfile.accept(profile));
        return button;
    }

    private JButton addProfileButton() {
        JButton button = new RoundedCardButton();
        button.setBackground(UiTheme.DUSK_BLUE);
        button.setPreferredSize(new Dimension(UiMetrics.CATALOG_CARD_WIDTH, UiMetrics.CATALOG_CARD_HEIGHT));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setLayout(new BoxLayout(button, BoxLayout.Y_AXIS));
        javax.swing.JLabel plus = new javax.swing.JLabel("+", SwingConstants.CENTER);
        plus.setForeground(UiTheme.HONEYDEW);
        plus.setFont(UiTheme.font(48, Font.PLAIN));
        plus.setPreferredSize(new Dimension(126, 126));
        plus.setMinimumSize(new Dimension(126, 126));
        plus.setMaximumSize(new Dimension(126, 126));
        plus.setAlignmentX(Component.CENTER_ALIGNMENT);
        javax.swing.JLabel label = new javax.swing.JLabel("Nuovo profilo", SwingConstants.CENTER);
        label.setForeground(UiTheme.HONEYDEW);
        label.setFont(UiTheme.font(15, Font.PLAIN));
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.add(Box.createVerticalGlue());
        button.add(plus);
        forwardMouseClick(plus, button);
        button.add(Box.createVerticalStrut(12));
        button.add(label);
        forwardMouseClick(label, button);
        button.add(Box.createVerticalGlue());
        button.setToolTipText("Crea un nuovo profilo");
        button.getAccessibleContext().setAccessibleName("Crea un nuovo profilo");
        button.addActionListener(event -> createProfile.accept(null));
        return button;
    }

    static void forwardMouseClick(Component child, JButton button) {
        child.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent event) {
                if (javax.swing.SwingUtilities.isLeftMouseButton(event) && button.isEnabled()) {
                    button.doClick();
                }
            }
        });
    }

    private static Color profileColor(CatalogProfile profile) {
        return UiTheme.colorFromHex(profile.avatarColorHex(),
                UiTheme.colorFromHex(UiTheme.fallbackAvatarColor(profile.id().toString()), UiTheme.DUSK_BLUE));
    }

    private static String initials(String name) {
        String trimmed = name.trim();
        return trimmed.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
    }

    private static final class ProfileRow extends JPanel implements Scrollable {
        private ProfileRow() {
            super(new java.awt.GridBagLayout());
            setOpaque(false);
        }

        private java.awt.GridBagConstraints constraints(int column) {
            return new java.awt.GridBagConstraints(column, 0, 1, 1, 0, 1,
                    java.awt.GridBagConstraints.CENTER, java.awt.GridBagConstraints.NONE,
                    new java.awt.Insets(10, 13, 10, 13), 0, 0);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(900, 280); }
        @Override public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 36;
        }
        @Override public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return Math.max(72, visibleRect.width - 72);
        }
        @Override public boolean getScrollableTracksViewportWidth() {
            java.awt.Container parent = getParent();
            return parent instanceof javax.swing.JViewport viewport
                    && getPreferredSize().width <= viewport.getWidth();
        }
        @Override public boolean getScrollableTracksViewportHeight() { return true; }
    }
}
