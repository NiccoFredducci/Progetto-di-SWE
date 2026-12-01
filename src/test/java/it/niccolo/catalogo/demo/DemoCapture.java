package it.niccolo.catalogo.demo;

import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.RootPaneContainer;

/** Optional demo-only capture of the application's own rendered Swing tree. */
final class DemoCapture {
    private DemoCapture() { }
    static void install() {
        if (!Boolean.getBoolean("catalog.demo.capture")) return;
        KeyboardFocusManager manager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        manager.addKeyEventDispatcher(new java.awt.KeyEventDispatcher() {
            private int index;
            @Override public boolean dispatchKeyEvent(KeyEvent event) {
                if (event.getKeyCode() != KeyEvent.VK_F12) return false;
                if (event.getID() == KeyEvent.KEY_PRESSED && manager.getActiveWindow() instanceof RootPaneContainer window) {
                    var root = window.getRootPane();
                    if (root.getWidth() > 0 && root.getHeight() > 0) {
                        try {
                            BufferedImage image = new BufferedImage(root.getWidth(), root.getHeight(), BufferedImage.TYPE_INT_RGB);
                            Graphics2D graphics = image.createGraphics();
                            root.printAll(graphics); graphics.dispose();
                            Path directory = Files.createDirectories(Path.of("target", "screenshots"));
                            ImageIO.write(image, "png", directory.resolve(String.format("screen-%02d.png", ++index)).toFile());
                        } catch (java.io.IOException error) { throw new java.io.UncheckedIOException(error); }
                    }
                }
                return true;
            }
        });
    }
}
