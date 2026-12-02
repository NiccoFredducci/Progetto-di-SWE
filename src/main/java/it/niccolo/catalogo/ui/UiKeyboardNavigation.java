package it.niccolo.catalogo.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.FocusTraversalPolicy;
import java.awt.AWTEvent;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JPopupMenu;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

/** Installs a predictable Tab order and arrow navigation for button controls. */
final class UiKeyboardNavigation {
    private static final Map<JComponent, ScreenState> STATES = new WeakHashMap<>();
    private static final Object DISMISS_ON_ESCAPE = new Object();

    private UiKeyboardNavigation() { }

    static void install(JComponent root) {
        install(root, null);
    }

    static void install(JComponent root, Runnable dismissOnEscape) {
        root.putClientProperty(DISMISS_ON_ESCAPE, dismissOnEscape);
        if (STATES.containsKey(root)) {
            refreshControls(root);
            return;
        }
        root.setFocusCycleRoot(true);
        root.setFocusTraversalPolicy(new ScreenTraversalPolicy(root));
        ScreenState state = new ScreenState();
        synchronized (STATES) { STATES.put(root, state); }
        registerPointerObserver(root, state);
        registerKeyboardDispatcher(root, state);
        root.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.DISPLAYABILITY_CHANGED) != 0) {
                updateRegistration(root, state);
            }
        });
        updateRegistration(root, state);
        refreshControls(root);
    }

    private static void updateRegistration(JComponent root, ScreenState state) {
        if (state.registered == root.isDisplayable()) return;
        state.registered = root.isDisplayable();
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        var keyboard = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        if (state.registered) {
            toolkit.addAWTEventListener(state.pointerObserver, AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK);
            keyboard.addKeyEventDispatcher(state.keyDispatcher);
        } else {
            toolkit.removeAWTEventListener(state.pointerObserver);
            keyboard.removeKeyEventDispatcher(state.keyDispatcher);
            state.reactivationKey = KeyEvent.VK_UNDEFINED;
            state.suppressTyped = false;
        }
    }

    /** Registers controls added by a newly rendered catalog without installing another dispatcher. */
    static void refreshControls(JComponent root) {
        ScreenState state = STATES.get(root);
        if (state == null) return;
        for (Component component : controls(root)) {
            if (component instanceof JComponent control) {
                if (control.getClientProperty(ScreenState.class) == state) continue;
                control.putClientProperty(ScreenState.class, state);
                control.addFocusListener(new java.awt.event.FocusAdapter() {
                    @Override public void focusGained(java.awt.event.FocusEvent event) {
                        if (state.keyboardMode) {
                            reveal(control);
                            refresh(root, state);
                        }
                    }

                    @Override public void focusLost(java.awt.event.FocusEvent event) {
                        if (state.keyboardMode) refresh(root, state);
                    }
                });
            }
            if (!(component instanceof AbstractButton button)) continue;
            bindArrow(button, root, KeyEvent.VK_LEFT, -1);
            bindArrow(button, root, KeyEvent.VK_UP, -1);
            bindArrow(button, root, KeyEvent.VK_RIGHT, 1);
            bindArrow(button, root, KeyEvent.VK_DOWN, 1);
        }
        refresh(root, state);
    }

    private static void reveal(JComponent control) {
        // A catalog card is inside two viewports. Scrolling only the inner one
        // would leave a focused card above or below the visible catalog page.
        Component visible = control instanceof RoundedCardButton button && button.isFullBleed()
                && control.getParent() != null ? control.getParent() : control;
        for (Container ancestor = control.getParent(); ancestor != null; ancestor = ancestor.getParent()) {
            if (ancestor instanceof javax.swing.JViewport viewport) {
                viewport.scrollRectToVisible(SwingUtilities.convertRectangle(visible,
                        new java.awt.Rectangle(visible.getSize()), viewport));
            }
        }
    }

    private static void usePointer(JComponent root, ScreenState state, JComponent target) {
        if (!state.keyboardMode && state.pointerTarget.get() == target) return;
        if (state.keyboardMode && target == null) {
            Component focused = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            if (canResumeFrom(root, focused)) {
                state.lastTarget = new WeakReference<>(focused);
            }
        }
        state.keyboardMode = false;
        state.pointerTarget = new WeakReference<>(target);
        if (target != null) {
            state.lastTarget = new WeakReference<>(target);
            target.requestFocusInWindow();
        }
        refresh(root, state);
    }

    private static void useKeyboard(JComponent root, ScreenState state, Component eventTarget) {
        if (!state.keyboardMode) {
            state.keyboardMode = true;
            Component target = state.pointerTarget.get();
            if (target == null) target = state.lastTarget.get();
            if (!canResumeFrom(root, target)) target = eventTarget;
            if (!canResumeFrom(root, target)) {
                target = root.getFocusTraversalPolicy().getDefaultComponent(root);
            }
            if (target != null && !target.hasFocus()) target.requestFocusInWindow();
            refresh(root, state);
        }
    }

    private static boolean canResumeFrom(JComponent root, Component target) {
        return target instanceof JComponent control && control.isShowing()
                && isNavigableControl(control) && belongsToScreen(root, target);
    }

    private static void registerKeyboardDispatcher(JComponent root, ScreenState state) {
        WeakReference<JComponent> rootReference = new WeakReference<>(root);
        KeyEventDispatcher dispatcher = event -> {
            JComponent currentRoot = rootReference.get();
            if (currentRoot == null || !isActiveScreen(currentRoot)) return false;
            Component source = event.getComponent();
            if (currentRoot.getClientProperty(DISMISS_ON_ESCAPE) instanceof Runnable dismiss
                    && event.getID() == KeyEvent.KEY_PRESSED
                    && event.getKeyCode() == KeyEvent.VK_ESCAPE
                    && windowOf(source) == SwingUtilities.getWindowAncestor(currentRoot)) {
                dismiss.run();
                return true;
            }
            if (!belongsToScreen(currentRoot, source)) return false;
            return dispatchKey(currentRoot, state, event);
        };
        state.keyDispatcher = dispatcher;
    }

    private static boolean dispatchKey(JComponent root, ScreenState state, KeyEvent event) {
        int id = event.getID();
        int keyCode = event.getKeyCode();
        if (keyCode == KeyEvent.VK_F11) return false;

        // Consume the whole wake-up keystroke, including auto-repeat, typed
        // events and release; some Swing actions are attached to key release.
        if (state.reactivationKey != KeyEvent.VK_UNDEFINED) {
            if (keyCode == state.reactivationKey && id == KeyEvent.KEY_RELEASED) {
                state.reactivationKey = KeyEvent.VK_UNDEFINED;
                state.suppressTyped = false;
                return true;
            }
            if (id == KeyEvent.KEY_PRESSED) {
                state.suppressTyped = keyCode == state.reactivationKey;
                if (state.suppressTyped) return true;
            } else if (id == KeyEvent.KEY_TYPED && state.suppressTyped) {
                return true;
            }
        }

        if (id != KeyEvent.KEY_PRESSED && id != KeyEvent.KEY_TYPED) return false;
        if (id == KeyEvent.KEY_PRESSED && isModifier(keyCode)) return false;

        boolean restoreOnly = !state.keyboardMode && !canResumeFrom(root, state.pointerTarget.get());
        useKeyboard(root, state, event.getComponent());
        if (!restoreOnly) return false;

        if (id == KeyEvent.KEY_PRESSED) {
            state.reactivationKey = keyCode;
            state.suppressTyped = true;
        }
        return true;
    }

    private static boolean isModifier(int keyCode) {
        return keyCode == KeyEvent.VK_SHIFT || keyCode == KeyEvent.VK_CONTROL
                || keyCode == KeyEvent.VK_ALT || keyCode == KeyEvent.VK_META
                || keyCode == KeyEvent.VK_ALT_GRAPH;
    }

    /** Returns focus to the screen that opened the overlay, without inventing a hover. */
    static void resumeAfterOverlay(JComponent screen, JComponent opener, JComponent overlay) {
        ScreenState state = STATES.get(screen);
        ScreenState overlayState = STATES.get(overlay);
        if (state == null) return;
        boolean keyboardMode = overlayState == null || overlayState.keyboardMode;
        SwingUtilities.invokeLater(() -> {
            if (!isActiveScreen(screen)) return;
            state.keyboardMode = keyboardMode;
            JComponent hovered = null;
            if (!keyboardMode) {
                var pointer = MouseInfo.getPointerInfo();
                if (pointer != null) {
                    Component component = componentAt(SwingUtilities.getWindowAncestor(screen),
                            pointer.getLocation());
                    if (component != null && belongsToScreen(screen, component)) {
                        hovered = nearestControl(screen, component);
                    }
                }
            }
            state.pointerTarget = new WeakReference<>(hovered);
            Component target = hovered == null ? opener : hovered;
            state.lastTarget = new WeakReference<>(target);
            target.requestFocusInWindow();
            refresh(screen, state);
        });
    }

    private static void registerPointerObserver(JComponent root, ScreenState state) {
        WeakReference<JComponent> rootReference = new WeakReference<>(root);
        AWTEventListener observer = event -> {
            if (!(event instanceof MouseEvent mouseEvent)
                    || mouseEvent.getID() != MouseEvent.MOUSE_ENTERED
                    && mouseEvent.getID() != MouseEvent.MOUSE_EXITED
                    && mouseEvent.getID() != MouseEvent.MOUSE_MOVED
                    && mouseEvent.getID() != MouseEvent.MOUSE_DRAGGED
                    && mouseEvent.getID() != MouseEvent.MOUSE_PRESSED) return;
            JComponent currentRoot = rootReference.get();
            if (currentRoot == null || !isActiveScreen(currentRoot)) return;
            Component source = mouseEvent.getComponent();
            Window screenWindow = SwingUtilities.getWindowAncestor(currentRoot);
            Window sourceWindow = windowOf(source);
            if (sourceWindow != screenWindow && !belongsToScreen(currentRoot, source)) return;

            // Mouse exit events still name the component being left. Also, empty
            // panels may deliver movement to the containing window instead.
            // Resolve the visible component at the actual pointer position.
            Component hovered = componentAt(sourceWindow, mouseEvent.getLocationOnScreen());
            if (hovered == null && sourceWindow != screenWindow) {
                hovered = componentAt(screenWindow, mouseEvent.getLocationOnScreen());
            }
            JComponent target = hovered != null && belongsToScreen(currentRoot, hovered)
                    ? nearestControl(currentRoot, hovered) : null;
            usePointer(currentRoot, state, target);
        };
        state.pointerObserver = observer;
    }

    private static boolean isActiveScreen(JComponent root) {
        if (!root.isShowing()) return false;
        JRootPane pane = SwingUtilities.getRootPane(root);
        Component glass = pane == null ? null : pane.getGlassPane();
        return glass == null || !glass.isVisible() || root == glass
                || SwingUtilities.isDescendingFrom(root, glass);
    }

    private static Window windowOf(Component component) {
        return component instanceof Window window ? window : SwingUtilities.getWindowAncestor(component);
    }

    private static Component componentAt(Window window, Point screenPoint) {
        if (window == null || !window.isShowing()) return null;
        Point local = new Point(screenPoint);
        SwingUtilities.convertPointFromScreen(local, window);
        return SwingUtilities.getDeepestComponentAt(window, local.x, local.y);
    }

    private static boolean belongsToScreen(JComponent root, Component source) {
        if (source == root || javax.swing.SwingUtilities.isDescendingFrom(source, root)) return true;
        if (!root.isShowing()) return false;
        // Lightweight popup menus can live in the window's layered pane rather
        // than under the screen component. Associate them through their invoker,
        // while leaving glass-pane overlays owned by other screens alone.
        Component ancestor = source;
        while (ancestor != null) {
            if (ancestor instanceof FormPopupMenu menu) {
                return SwingUtilities.isDescendingFrom(menu.anchor(), root);
            }
            if (ancestor instanceof JPopupMenu popup) {
                Component invoker = popup.getInvoker();
                return invoker == root || invoker != null
                        && javax.swing.SwingUtilities.isDescendingFrom(invoker, root);
            }
            ancestor = ancestor.getParent();
        }
        Window screenWindow = javax.swing.SwingUtilities.getWindowAncestor(root);
        Window sourceWindow = windowOf(source);
        // A different screen can be shown as the frame's glass pane. It is
        // not a popup and must not activate the underlying screen's observer.
        if (sourceWindow == screenWindow) return false;
        while (sourceWindow != null) {
            if (sourceWindow == screenWindow) return true;
            // Modal file choosers and confirmations keep their own Swing focus.
            if (sourceWindow instanceof Dialog) return false;
            sourceWindow = sourceWindow.getOwner();
        }
        return false;
    }

    private static JComponent nearestControl(Container root, Component source) {
        Component current = source;
        while (current != null && current != root) {
            if (current instanceof JComponent control && isNavigableControl(control)) {
                return control;
            }
            if (current instanceof SearchBar searchBar) return searchBar.searchField();
            if (current instanceof FormPopupMenu menu) return menu.anchor();
            if (current instanceof JComponent panel
                    && panel.getClientProperty(JTextComponent.class) instanceof JTextComponent text) return text;
            current = current.getParent();
        }
        return null;
    }

    private static boolean isNavigableControl(JComponent component) {
        return component.isFocusable() && component.isEnabled()
                && (component instanceof AbstractButton || component instanceof JTextComponent
                || component instanceof JComboBox<?>);
    }

    private static void refresh(JComponent root, ScreenState state) {
        for (Component component : controls(root)) {
            if (component instanceof RoundedCardButton button) {
                button.setHighlighted(isHighlighted(state, component));
            } else if (component instanceof RoundedTextField field) {
                field.setHighlighted(isHighlighted(state, component));
            } else {
                component.repaint();
                if (component instanceof JTextComponent text) {
                    var scroll = SwingUtilities.getAncestorOfClass(javax.swing.JScrollPane.class, text);
                    if (scroll instanceof JComponent frame && frame.getClientProperty(JTextComponent.class) == text) {
                        frame.repaint();
                    }
                }
            }
            if (component instanceof JComponent anchor && FormPopupMenu.attachedTo(anchor) != null) {
                FormPopupMenu.attachedTo(anchor).repaint();
            }
        }
    }

    static boolean isHighlighted(Component component) {
        synchronized (STATES) {
            for (Map.Entry<JComponent, ScreenState> entry : STATES.entrySet()) {
                if (entry.getKey() != null && javax.swing.SwingUtilities.isDescendingFrom(component, entry.getKey())) {
                    return isHighlighted(entry.getValue(), component);
                }
                if (entry.getValue().pointerTarget.get() == component) {
                    return isHighlighted(entry.getValue(), component);
                }
            }
        }
        return component.hasFocus();
    }

    private static boolean isHighlighted(ScreenState state, Component component) {
        return state.keyboardMode ? component.hasFocus() : state.pointerTarget.get() == component;
    }

    private static final class ScreenState {
        private WeakReference<Component> pointerTarget = new WeakReference<>(null);
        private WeakReference<Component> lastTarget = new WeakReference<>(null);
        private AWTEventListener pointerObserver;
        private KeyEventDispatcher keyDispatcher;
        private boolean registered;
        private boolean keyboardMode = true;
        private int reactivationKey = KeyEvent.VK_UNDEFINED;
        private boolean suppressTyped;
    }

    private static void bindArrow(AbstractButton button, JComponent root, int keyCode, int delta) {
        String actionName = "screen-arrow-" + keyCode;
        button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(keyCode, 0), actionName);
        button.getActionMap().put(actionName, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                Object custom = button.getClientProperty(ArrowNavigator.class);
                if (custom instanceof ArrowNavigator navigator) {
                    Component target = navigator.target(keyCode);
                    if (target != null) target.requestFocusInWindow();
                    return;
                }
                List<Component> items = controls(root);
                int index = items.indexOf(button);
                if (index >= 0 && items.size() > 1) {
                    items.get(Math.floorMod(index + delta, items.size())).requestFocusInWindow();
                }
            }
        });
    }

    @FunctionalInterface interface ArrowNavigator { Component target(int keyCode); }

    static void setArrowNavigator(AbstractButton button, ArrowNavigator navigator) {
        button.putClientProperty(ArrowNavigator.class, navigator);
    }

    private static List<Component> controls(Container root) {
        List<Component> result = new ArrayList<>();
        collect(root, result);
        return result;
    }

    private static void collect(Container parent, List<Component> result) {
        for (Component component : parent.getComponents()) {
            if (!component.isVisible() || !component.isEnabled()) continue;
            if (component.isFocusable() && component != parent
                    && (component instanceof AbstractButton || component instanceof JTextComponent
                    || component instanceof JComboBox<?>)) result.add(component);
            if (component instanceof Container nested) collect(nested, result);
        }
    }

    private static final class ScreenTraversalPolicy extends FocusTraversalPolicy {
        private final Container root;

        ScreenTraversalPolicy(Container root) { this.root = root; }

        @Override public Component getComponentAfter(Container container, Component current) {
            return adjacent(current, 1);
        }

        @Override public Component getComponentBefore(Container container, Component current) {
            return adjacent(current, -1);
        }

        @Override public Component getFirstComponent(Container container) {
            List<Component> items = controls(root);
            return items.isEmpty() ? null : items.get(0);
        }

        @Override public Component getLastComponent(Container container) {
            List<Component> items = controls(root);
            return items.isEmpty() ? null : items.get(items.size() - 1);
        }

        @Override public Component getDefaultComponent(Container container) {
            return getFirstComponent(container);
        }

        private Component adjacent(Component current, int delta) {
            List<Component> items = controls(root);
            if (items.isEmpty()) return null;
            int index = items.indexOf(current);
            if (index < 0) return delta > 0 ? items.get(0) : items.get(items.size() - 1);
            return items.get(Math.floorMod(index + delta, items.size()));
        }
    }
}
