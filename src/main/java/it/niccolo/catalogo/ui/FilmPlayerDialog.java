package it.niccolo.catalogo.ui;

import it.niccolo.catalogo.film.application.FilmPlaybackSource;
import it.niccolo.catalogo.framework.domain.CatalogMedia;
import java.awt.*;
import java.awt.event.AWTEventListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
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
    private static final int CONTROLS_IDLE_MS = 2500;
    private final JFXPanel video = new JFXPanel();
    private final JPanel content = new JPanel(new BorderLayout(0, 10));
    private final JPanel controls = new JPanel();
    private final FlatButton toggle = new FlatButton("Pausa");
    private final FlatButton fullscreenButton = FlatButton.circle(UiIcon.fullscreen(false));
    private final JSlider position = new JSlider(0, 1000, 0);
    private final JSlider volume = new JSlider(0, 100, 75);
    private final JLabel time = new JLabel("00:00 / 00:00");
    private final JLabel status = new JLabel("Caricamento video…");
    private final Timer idle = new Timer(CONTROLS_IDLE_MS, event -> hideFullscreenControls());
    private final AWTEventListener interaction = this::fullscreenInteraction;
    private JDialog fullscreen;
    private GraphicsDevice fullscreenDevice;
    private boolean playbackFailed;
    private MediaPlayer player; // only accessed on JavaFX application thread
    private MediaView view; // JavaFX thread only
    private volatile boolean closed;
    private boolean adjusting;
    private boolean draggingPosition;
    private int displayedPosition;
    private boolean ended; // JavaFX thread only
    private double totalSeconds;

    static void open(Component parent, CatalogMedia film) {
        try {
            URI uri = FilmPlaybackSource.resolve(film.filePath());
            Window owner = SwingUtilities.getWindowAncestor(parent);
            FilmPlayerDialog dialog = new FilmPlayerDialog(owner, film.title(), uri);
            dialog.setVisible(true);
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
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        status.setForeground(UiTheme.HONEYDEW); time.setForeground(UiTheme.HONEYDEW);
        controls.add(status);
        position.setOpaque(false); position.setEnabled(false);
        position.getAccessibleContext().setAccessibleName("Posizione video"); controls.add(position);
        JPanel commands = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0)); commands.setOpaque(false);
        toggle.reserveLabelSpace("Pausa", "Riproduci"); toggle.setEnabled(false);
        toggle.addActionListener(e -> withPlayer(p -> {
            if (ended || p.getCurrentTime().greaterThanOrEqualTo(p.getTotalDuration())) {
                resetTimeline();
                loadPlayer(uri, Duration.ZERO, true, p.getVolume());
            }
            else if (p.getStatus() == MediaPlayer.Status.PLAYING) p.pause();
            else p.play();
        }));
        commands.add(toggle); commands.add(time);
        JLabel volumeLabel = new JLabel("Volume"); volumeLabel.setForeground(UiTheme.HONEYDEW); commands.add(volumeLabel);
        volume.setOpaque(false); volume.setPreferredSize(new Dimension(110, 30));
        volume.getAccessibleContext().setAccessibleName("Volume video"); commands.add(volume);
        fullscreenButton.addActionListener(event -> toggleFullscreen());
        updateFullscreenButton(false);
        commands.add(fullscreenButton);
        controls.add(commands); content.add(controls, BorderLayout.SOUTH);
        position.addChangeListener(e -> {
            if (adjusting || !position.isEnabled()) return;
            if (position.getValueIsAdjusting()) { draggingPosition = true; return; }
            int value = position.getValue();
            if (!draggingPosition && value == displayedPosition) return;
            draggingPosition = false;
            displayedPosition = value;
            // Seeking to the exact endpoint can immediately trigger end-of-media.
            Duration target = Duration.seconds(Math.min(value, position.getMaximum() - 1)
                    * totalSeconds / position.getMaximum());
            withPlayer(p -> {
                if (ended) {
                    resetTimeline();
                    loadPlayer(uri, target, false, p.getVolume());
                } else p.seek(target);
            });
        });
        volume.addChangeListener(e -> { double value = volume.getValue() / 100.0; withPlayer(p -> p.setVolume(value)); });
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        bindFullscreenKey(getRootPane());
        idle.setRepeats(false);
        setContentPane(content); pack(); setMinimumSize(new Dimension(620, 420)); setLocationRelativeTo(owner);
        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent event) {
                if (closed) return;
                toggleFullscreen();
                SwingUtilities.invokeLater(() -> Platform.runLater(() ->
                        loadPlayer(uri, Duration.ZERO, true, .75)));
            }
        });
    }

    private void bindFullscreenKey(JRootPane root) {
        root.registerKeyboardAction(event -> toggleFullscreen(), KeyStroke.getKeyStroke("F11"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void toggleFullscreen() {
        if (fullscreen != null) {
            exitFullscreen();
            return;
        }
        GraphicsConfiguration monitor = getGraphicsConfiguration();
        fullscreenDevice = monitor.getDevice();
        fullscreen = new JDialog(this, getTitle(), ModalityType.MODELESS, monitor);
        fullscreen.setUndecorated(true);
        fullscreen.setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        fullscreen.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { exitFullscreen(); }
        });
        fullscreen.getRootPane().registerKeyboardAction(event -> exitFullscreen(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        bindFullscreenKey(fullscreen.getRootPane());

        JLayeredPane layers = new JLayeredPane() {
            @Override public void doLayout() {
                video.setBounds(0, 0, getWidth(), getHeight());
                int width = Math.min(960, getWidth() - 24);
                int height = controls.getPreferredSize().height;
                controls.setBounds((getWidth() - width) / 2, getHeight() - height - 12, width, height);
            }
        };
        layers.setFocusable(true);
        controls.setOpaque(true);
        controls.setBackground(UiTheme.SPACE_INDIGO);
        controls.setBorder(BorderFactory.createEmptyBorder(4, 12, 8, 12));
        layers.add(video, JLayeredPane.DEFAULT_LAYER);
        layers.add(controls, JLayeredPane.PALETTE_LAYER);
        fullscreen.setContentPane(layers);
        fullscreen.setBounds(monitor.getBounds());
        if (fullscreenDevice.isFullScreenSupported()) fullscreenDevice.setFullScreenWindow(fullscreen);
        else fullscreen.setVisible(true);
        Toolkit.getDefaultToolkit().addAWTEventListener(interaction, AWTEvent.MOUSE_MOTION_EVENT_MASK
                | AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_WHEEL_EVENT_MASK | AWTEvent.KEY_EVENT_MASK);
        updateFullscreenButton(true);
        showFullscreenControls();
        fullscreenButton.requestFocusInWindow();
    }

    private void exitFullscreen() {
        if (fullscreen == null) return;
        JDialog previous = fullscreen;
        fullscreen = null;
        idle.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(interaction);
        if (fullscreenDevice.getFullScreenWindow() == previous) fullscreenDevice.setFullScreenWindow(null);
        fullscreenDevice = null;
        controls.setOpaque(false);
        controls.setBorder(null);
        controls.setVisible(true);
        content.add(video, BorderLayout.CENTER);
        content.add(controls, BorderLayout.SOUTH);
        previous.dispose();
        updateFullscreenButton(false);
        content.revalidate();
        content.repaint();
        SwingUtilities.invokeLater(() -> {
            if (!closed && isShowing()) {
                toFront();
                fullscreenButton.requestFocusInWindow();
            }
        });
    }

    private void updateFullscreenButton(boolean active) {
        String label = active ? "Esci da schermo intero" : "Schermo intero";
        fullscreenButton.setIcon(UiIcon.fullscreen(active));
        fullscreenButton.setToolTipText(label + " (F11)");
        fullscreenButton.getAccessibleContext().setAccessibleName(label);
    }

    private void fullscreenInteraction(AWTEvent event) {
        if (fullscreen == null || !(event.getSource() instanceof Component component)
                || !SwingUtilities.isDescendingFrom(component, fullscreen)) return;
        if (event instanceof KeyEvent key && key.getID() == KeyEvent.KEY_PRESSED
                || event instanceof MouseEvent mouse && switch (mouse.getID()) {
                    case MouseEvent.MOUSE_MOVED, MouseEvent.MOUSE_DRAGGED, MouseEvent.MOUSE_PRESSED,
                            MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_WHEEL -> true;
                    default -> false;
                }) showFullscreenControls();
    }

    private void showFullscreenControls() {
        controls.setVisible(true);
        idle.restart();
    }

    private void hideFullscreenControls() {
        if (fullscreen == null || playbackFailed) return;
        if (position.getValueIsAdjusting() || volume.getValueIsAdjusting()) {
            idle.restart();
            return;
        }
        controls.setVisible(false);
        fullscreen.getContentPane().requestFocusInWindow();
    }

    private void resetTimeline() {
        onSwing(() -> {
            position.setEnabled(false);
            toggle.setEnabled(false);
            draggingPosition = false;
            updatePosition(0);
            status.setText("Caricamento video…");
        });
    }

    private void updatePosition(double seconds) {
        time.setText(format(seconds) + " / " + format(totalSeconds));
        if (position.getValueIsAdjusting() || totalSeconds <= 0) return;
        adjusting = true;
        displayedPosition = (int) Math.clamp(seconds / totalSeconds * position.getMaximum(), 0, position.getMaximum());
        position.setValue(displayedPosition);
        adjusting = false;
    }

    private void loadPlayer(URI uri, Duration start, boolean autoplay, double initialVolume) {
        if (closed) return;
        try {
            if (view == null) {
                view = new MediaView();
                StackPane pane = new StackPane(view);
                pane.setStyle("-fx-background-color: black;");
                view.setPreserveRatio(true);
                view.fitWidthProperty().bind(pane.widthProperty());
                view.fitHeightProperty().bind(pane.heightProperty());
                video.setScene(new Scene(pane));
            }
            if (player != null) {
                view.setMediaPlayer(null);
                MediaPlayer previous = player;
                player = null;
                previous.dispose();
            }
            ended = false;
            Media media = new Media(uri.toASCIIString());
            player = new MediaPlayer(media);
            MediaPlayer local = player;
            view.setMediaPlayer(local);
            Runnable error = () -> {
                if (player == local) fail(local.getError() != null ? local.getError().getMessage() : "Formato o codec non supportato.");
            };
            media.setOnError(error); local.setOnError(error); local.setOnHalted(error);
            local.setVolume(initialVolume);
            local.setOnReady(() -> {
                if (player != local || closed) return;
                double duration = local.getTotalDuration().toSeconds();
                onSwing(() -> { totalSeconds = Double.isFinite(duration) ? duration : 0;
                    updatePosition(start.toSeconds());
                    position.setEnabled(totalSeconds > 0); toggle.setEnabled(true);
                    toggle.setText(autoplay ? "Pausa" : "Riproduci"); status.setText(" "); });
                if (start.greaterThan(Duration.ZERO)) local.seek(start);
                if (autoplay) local.play();
            });
            local.setOnPlaying(() -> { if (player == local && !ended) onSwing(() -> { toggle.setText("Pausa"); status.setText(" "); }); });
            local.setOnPaused(() -> { if (player == local) onSwing(() -> toggle.setText("Riproduci")); });
            local.setOnEndOfMedia(() -> {
                if (player != local) return;
                ended = true;
                onSwing(() -> { updatePosition(totalSeconds); toggle.setText("Riproduci"); status.setText("Riproduzione terminata"); });
            });
            local.currentTimeProperty().addListener((obs, previous, current) -> {
                if (player == local && !ended) onSwing(() -> updatePosition(current.toSeconds()));
            });
        } catch (RuntimeException | LinkageError error) { fail(error.getMessage()); }
    }

    private void fail(String detail) {
        onSwing(() -> {
            playbackFailed = true;
            if (fullscreen != null) showFullscreenControls();
            status.setText("Impossibile riprodurre il video: file non valido o codec non supportato.");
            status.setToolTipText(detail);
            status.setForeground(UiTheme.ERROR_RED);
            toggle.setEnabled(false);
            position.setEnabled(false);
        });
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
            exitFullscreen();
            closed = true;
            Platform.runLater(() -> {
                if (view != null) view.setMediaPlayer(null);
                MediaPlayer previous = player;
                player = null;
                if (previous != null) previous.dispose();
                video.setScene(null);
            });
        }
        super.dispose();
    }

    static void shutdownRuntime() { if (runtimeStarted) Platform.exit(); }
}
