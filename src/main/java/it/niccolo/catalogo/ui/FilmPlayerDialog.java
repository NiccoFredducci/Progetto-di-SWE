package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.film.application.FilmPlaybackSource;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import java.awt.*;
import java.net.URI;
import javax.swing.*;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;

/** A Swing-owned playback dialog; only the video surface uses JavaFX. */
final class FilmPlayerDialog extends JDialog {
    private static boolean runtimeStarted;
    private final JFXPanel video = new JFXPanel();
    private final FlatButton toggle = new FlatButton("Pausa");
    private final JSlider position = new JSlider(0, 1000, 0);
    private final JSlider volume = new JSlider(0, 100, 75);
    private final JLabel time = new JLabel("00:00 / 00:00");
    private final JLabel status = new JLabel("Caricamento video…");
    private MediaPlayer player; // only accessed on JavaFX application thread
    private volatile boolean closed;
    private boolean adjusting;
    private boolean ended; // JavaFX thread only
    private double totalSeconds;

    static void open(Component parent, CatalogMedia film) {
        try {
            URI uri = FilmPlaybackSource.resolve(film.filePath());
            Window owner = SwingUtilities.getWindowAncestor(parent);
            new FilmPlayerDialog(owner, film.title(), uri).setVisible(true);
        } catch (RuntimeException | LinkageError error) {
            JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(parent), "Impossibile riprodurre il film.\n" + error.getMessage(),
                    "Riproduzione", JOptionPane.ERROR_MESSAGE);
        }
    }

    private FilmPlayerDialog(Window owner, String title, URI uri) {
        super(owner, "Riproduzione — " + title, ModalityType.APPLICATION_MODAL);
        runtimeStarted = true;
        Platform.setImplicitExit(false);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(UiTheme.SPACE_INDIGO);
        content.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JPanel header = new JPanel(new BorderLayout()); header.setOpaque(false);
        FlatButton back = new FlatButton("Indietro"); back.setIcon(UiIcon.back());
        back.addActionListener(e -> dispose()); header.add(back, BorderLayout.WEST);
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(UiTheme.font(18, Font.BOLD)); heading.setForeground(UiTheme.HONEYDEW);
        header.add(heading, BorderLayout.CENTER);
        header.add(Box.createHorizontalStrut(back.getPreferredSize().width), BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);
        video.setPreferredSize(new Dimension(900, 506)); video.setFocusable(false);
        content.add(video, BorderLayout.CENTER);
        JPanel controls = new JPanel(); controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        status.setForeground(UiTheme.HONEYDEW); time.setForeground(UiTheme.HONEYDEW);
        controls.add(status);
        position.setOpaque(false); position.setEnabled(false);
        position.getAccessibleContext().setAccessibleName("Posizione video"); controls.add(position);
        JPanel commands = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0)); commands.setOpaque(false);
        toggle.reserveLabelSpace("Pausa", "Riproduci"); toggle.setEnabled(false);
        toggle.addActionListener(e -> withPlayer(p -> {
            if (ended) { ended = false; p.stop(); p.seek(Duration.ZERO); p.play(); }
            else if (p.getStatus() == MediaPlayer.Status.PLAYING) p.pause();
            else { if (p.getCurrentTime().greaterThanOrEqualTo(p.getTotalDuration())) p.seek(Duration.ZERO); p.play(); }
        }));
        commands.add(toggle); commands.add(time);
        JLabel volumeLabel = new JLabel("Volume"); volumeLabel.setForeground(UiTheme.HONEYDEW); commands.add(volumeLabel);
        volume.setOpaque(false); volume.setPreferredSize(new Dimension(110, 30));
        volume.getAccessibleContext().setAccessibleName("Volume video"); commands.add(volume);
        controls.add(commands); content.add(controls, BorderLayout.SOUTH);
        position.addChangeListener(e -> {
            if (!adjusting && !position.getValueIsAdjusting() && totalSeconds > 0) {
                double seconds = position.getValue() * totalSeconds / 1000;
                withPlayer(p -> { if (ended) { ended = false; p.pause(); } p.seek(Duration.seconds(seconds)); });
            }
        });
        volume.addChangeListener(e -> { double value = volume.getValue() / 100.0; withPlayer(p -> p.setVolume(value)); });
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setContentPane(content); pack(); setMinimumSize(new Dimension(620, 420)); setLocationRelativeTo(owner);
        Platform.runLater(() -> initialize(uri));
    }

    private void initialize(URI uri) {
        if (closed) return;
        try {
            Media media = new Media(uri.toASCIIString());
            player = new MediaPlayer(media);
            MediaPlayer local = player;
            MediaView view = new MediaView(local);
            StackPane pane = new StackPane(view); pane.setStyle("-fx-background-color: black;");
            view.setPreserveRatio(true); view.fitWidthProperty().bind(pane.widthProperty());
            view.fitHeightProperty().bind(pane.heightProperty());
            video.setScene(new Scene(pane));
            Runnable error = () -> fail(local.getError() != null ? local.getError().getMessage() : "Formato o codec non supportato.");
            media.setOnError(error); local.setOnError(error); local.setOnHalted(error);
            local.setVolume(.75);
            local.setOnReady(() -> {
                double duration = local.getTotalDuration().toSeconds();
                onSwing(() -> { totalSeconds = Double.isFinite(duration) ? duration : 0;
                    position.setEnabled(totalSeconds > 0); toggle.setEnabled(true); status.setText(" "); });
                local.play();
            });
            local.setOnPlaying(() -> onSwing(() -> { toggle.setText("Pausa"); status.setText(" "); }));
            local.setOnPaused(() -> onSwing(() -> toggle.setText("Riproduci")));
            local.setOnEndOfMedia(() -> { ended = true; onSwing(() -> { toggle.setText("Riproduci"); status.setText("Riproduzione terminata"); }); });
            local.currentTimeProperty().addListener((obs, previous, current) -> {
                double seconds = current.toSeconds();
                onSwing(() -> {
                    time.setText(format(seconds) + " / " + format(totalSeconds));
                    if (!position.getValueIsAdjusting() && totalSeconds > 0) {
                        adjusting = true; position.setValue((int)Math.min(1000, seconds / totalSeconds * 1000)); adjusting = false;
                    }
                });
            });
        } catch (RuntimeException | LinkageError error) { fail(error.getMessage()); }
    }

    private void fail(String detail) {
        onSwing(() -> { status.setText("Impossibile riprodurre il video: file non valido o codec non supportato."); status.setToolTipText(detail); status.setForeground(UiTheme.ERROR_RED); toggle.setEnabled(false); position.setEnabled(false); });
    }

    private void withPlayer(java.util.function.Consumer<MediaPlayer> action) {
        Platform.runLater(() -> { if (!closed && player != null) action.accept(player); });
    }

    private void onSwing(Runnable update) {
        SwingUtilities.invokeLater(() -> { if (!closed) update.run(); });
    }

    static String format(double seconds) {
        long value = (long)Math.max(0, seconds);
        return value >= 3600 ? String.format("%d:%02d:%02d", value/3600, value/60%60, value%60)
                : String.format("%02d:%02d", value/60, value%60);
    }

    @Override public void dispose() {
        if (!closed) {
            closed = true;
            Platform.runLater(() -> { if (player != null) { player.dispose(); player = null; } video.setScene(null); });
        }
        super.dispose();
    }

    static void shutdownRuntime() { if (runtimeStarted) Platform.exit(); }
}
