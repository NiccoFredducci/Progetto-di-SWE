package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.framework.application.CatalogService;
import it.niccolo.catalogo.framework.domain.CatalogProfile;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

/** Shared create/edit profile form, connected to the application service. */
final class ProfileEditorPanel extends JPanel {
    private final CatalogService catalog;
    private final CatalogProfile original;
    private final Consumer<CatalogProfile> saved;
    private final Runnable cancelled;
    private final Runnable deleted;
    private final RoundedTextField name = new RoundedTextField(28);
    private final AvatarView avatar;
    private final JLabel photoLabel = new JLabel("Nessuna foto selezionata", SwingConstants.CENTER);
    private Path photoPath;
    private String colorHex;
    private final String initialColorHex;

    ProfileEditorPanel(CatalogService catalog, CatalogProfile original,
                       Consumer<CatalogProfile> saved, Runnable cancelled, Runnable deleted) {
        this.catalog = Objects.requireNonNull(catalog);
        this.original = original;
        this.saved = saved;
        this.cancelled = cancelled;
        this.deleted = deleted;
        this.photoPath = original == null ? null : original.photoPath();
        this.colorHex = original == null
                ? UiTheme.randomAvatarColorHex()
                : original.avatarColorHex() == null
                        ? UiTheme.fallbackAvatarColor(original.id().toString())
                        : original.avatarColorHex();
        this.initialColorHex = this.colorHex;

        setLayout(new BorderLayout());
        setBackground(UiTheme.SPACE_INDIGO);
        setBorder(BorderFactory.createEmptyBorder(UiMetrics.PAGE_MARGIN,
                UiMetrics.PAGE_PADDING, UiMetrics.PAGE_MARGIN, UiMetrics.PAGE_PADDING));
        FlatButton back = new FlatButton("Indietro");
        back.setIcon(UiIcon.back());
        back.addActionListener(event -> requestBack());
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(back, BorderLayout.WEST);
        add(top, BorderLayout.NORTH);

        JPanel paper = new JPanel(new GridBagLayout());
        paper.setOpaque(false);
        paper.setPreferredSize(new Dimension(860, 380));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(10, 14, 10, 14);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weighty = 0; constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 0.7;
        JLabel nameLabel = new JLabel("Nome");
        nameLabel.setForeground(UiTheme.HONEYDEW);
        nameLabel.setFont(UiTheme.font(17, Font.PLAIN));
        paper.add(nameLabel, constraints);
        constraints.gridy++;
        name.setFont(UiTheme.font(18, Font.PLAIN));
        name.setBackground(UiTheme.HONEYDEW);
        name.setForeground(UiTheme.SPACE_INDIGO);
        name.setText(original == null ? "" : original.name());
        paper.add(name, constraints);

        JPanel photoPanel = new JPanel();
        photoPanel.setOpaque(false);
        photoPanel.setLayout(new javax.swing.BoxLayout(photoPanel, javax.swing.BoxLayout.Y_AXIS));
        avatar = new AvatarView(initials(name.getText()), UiTheme.colorFromHex(colorHex, UiTheme.DUSK_BLUE), photoPath, 190);
        avatar.setAlignmentX(CENTER_ALIGNMENT);
        photoPanel.add(avatar);
        photoPanel.add(javax.swing.Box.createVerticalStrut(8));
        photoLabel.setForeground(UiTheme.HONEYDEW);
        photoLabel.setFont(UiTheme.font(12, Font.PLAIN));
        photoPanel.add(photoLabel);
        JPanel imageActions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER,
                UiMetrics.BUTTON_MARGIN, 5));
        imageActions.setOpaque(false);
        FlatButton load = new FlatButton("Carica foto");
        load.addActionListener(event -> choosePhoto());
        FlatButton removeOrColor = new FlatButton(photoPath == null ? "Cambia colore" : "Rimuovi");
        removeOrColor.reserveLabelSpace("Cambia colore", "Rimuovi");
        removeOrColor.addActionListener(event -> {
            if (photoPath != null) {
                photoPath = null;
                refreshAvatar();
            } else {
                chooseColor();
            }
        });
        imageActions.add(load);
        imageActions.add(removeOrColor);
        photoPanel.add(imageActions);
        constraints.gridx = 1;
        constraints.gridy = 0;
        constraints.gridheight = 2;
        constraints.weightx = 0.3;
        paper.add(photoPanel, constraints);
        name.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent event) { refreshAvatar(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent event) { refreshAvatar(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent event) { refreshAvatar(); }
        });
        refreshAvatar();
        JPanel center = new JPanel(new java.awt.GridBagLayout());
        center.setOpaque(false);
        center.add(paper);
        add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        if (original != null) {
            FlatButton delete = new FlatButton("Elimina profilo");
            delete.addActionListener(event -> deleteProfile());
            bottom.add(delete, BorderLayout.WEST);
        }
        FlatButton submit = new FlatButton(original == null ? "Crea profilo" : "Salva");
        submit.addActionListener(event -> save());
        name.addActionListener(event -> save());
        JPanel submitPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));
        submitPanel.setOpaque(false);
        submitPanel.add(submit);
        bottom.add(submitPanel, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);
        UiKeyboardNavigation.install(this);
    }

    private void save() {
        if (name.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Il nome è obbligatorio.",
                    "Dati mancanti", JOptionPane.WARNING_MESSAGE);
            name.requestFocusInWindow();
            return;
        }
        try {
            CatalogProfile result = original == null
                    ? catalog.createProfile(name.getText(), photoPath, colorHex)
                    : catalog.updateProfile(original.id(), name.getText(), photoPath, colorHex);
            saved.accept(result);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Impossibile salvare il profilo", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteProfile() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Eliminare il profilo «" + original.name() + "»? Le sue preferenze saranno rimosse, il catalogo condiviso resterà invariato.",
                "Conferma eliminazione", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            catalog.deleteProfile(original.id());
            deleted.run();
        }
    }

    private void requestBack() {
        if (!isDirty()) {
            cancelled.run();
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Le modifiche non salvate andranno perse. Vuoi uscire?",
                "Modifiche non salvate", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) cancelled.run();
    }

    private boolean isDirty() {
        return original == null ? !name.getText().isEmpty() || photoPath != null
                        || !Objects.equals(colorHex, initialColorHex)
                : !name.getText().equals(original.name())
                        || !Objects.equals(photoPath, original.photoPath())
                        || !Objects.equals(colorHex, initialColorHex);
    }

    private void choosePhoto() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Immagini", "png", "jpg", "jpeg", "gif", "bmp"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            photoPath = chooser.getSelectedFile().toPath();
            refreshAvatar();
        }
    }

    private void chooseColor() {
        Color initial = UiTheme.colorFromHex(colorHex, UiTheme.DUSK_BLUE);
        Color selected = javax.swing.JColorChooser.showDialog(this, "Colore dell'avatar", initial);
        if (selected != null) {
            colorHex = String.format("#%02X%02X%02X", selected.getRed(), selected.getGreen(), selected.getBlue());
            refreshAvatar();
        }
    }

    private void refreshAvatar() {
        if (avatar == null) return;
        avatar.setPlaceholder(initials(name.getText()), UiTheme.colorFromHex(colorHex, UiTheme.DUSK_BLUE));
        avatar.setPhotoPath(photoPath);
        photoLabel.setText(photoPath == null ? "Nessuna foto selezionata" : photoPath.getFileName().toString());
        for (java.awt.Component component : ((JPanel) avatar.getParent()).getComponents()) {
            if (component instanceof JPanel actions) {
                for (java.awt.Component action : actions.getComponents()) {
                    if (action instanceof FlatButton button && !button.getText().equals("Carica foto")) {
                        button.setText(photoPath == null ? "Cambia colore" : "Rimuovi");
                    }
                }
            }
        }
    }

    private static String initials(String value) {
        String text = value == null ? "" : value.trim();
        return text.isEmpty() ? "?" : text.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
    }
}
