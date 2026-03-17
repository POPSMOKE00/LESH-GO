package org.example.ui.customer;

import javafx.animation.PauseTransition;
import javafx.event.EventHandler;
import javafx.scene.Scene;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.example.backend.uiBackend.AppSettings;

public class KioskTimeout {

    private static final String KEY_INSTALLED = "timeout_installed";
    private static final String KEY_TIMER = "timeout_timer";

    public static void install(Scene scene) {
        if (scene == null) return;
        if (!isKioskScene(scene)) return;
        if (isStartPageScene(scene)) return;
        if (isMenuScene(scene)) return;

        Object already = scene.getProperties().get(KEY_INSTALLED);
        if (already instanceof Boolean && (Boolean) already) {
            reset(scene);
            return;
        }

        double seconds = Math.max(1, AppSettings.getTimeoutSeconds());
        scene.getProperties().put("timeout_seconds_cached", seconds);

        PauseTransition timer = new PauseTransition(Duration.seconds(seconds));
        timer.setOnFinished(e -> goToStart(scene));

        EventHandler<MouseEvent> mouse = e -> reset(scene);
        EventHandler<KeyEvent> key = e -> reset(scene);

        scene.addEventFilter(MouseEvent.MOUSE_MOVED, mouse);
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, mouse);
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, mouse);
        scene.addEventFilter(MouseEvent.MOUSE_RELEASED, mouse);
        scene.addEventFilter(MouseEvent.MOUSE_CLICKED, mouse);

        scene.addEventFilter(KeyEvent.KEY_PRESSED, key);
        scene.addEventFilter(KeyEvent.KEY_TYPED, key);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, key);

        scene.getProperties().put(KEY_TIMER, timer);
        scene.getProperties().put(KEY_INSTALLED, true);

        timer.playFromStart();
    }

    public static void reset(Scene scene) {
        if (scene == null) return;
        if (isStartPageScene(scene)) {
            stop(scene);
            return;
        }

        Object o = scene.getProperties().get(KEY_TIMER);
        if (o instanceof PauseTransition) {
            PauseTransition timer = (PauseTransition) o;
            timer.stop();
            Object cached = scene.getProperties().get("timeout_seconds_cached");
            double seconds = (cached instanceof Double) ? (Double) cached : Math.max(1, AppSettings.getTimeoutSeconds());
            timer.setDuration(Duration.seconds(seconds));
            timer.playFromStart();
        }
    }

    public static void stop(Scene scene) {
        if (scene == null) return;
        Object o = scene.getProperties().get(KEY_TIMER);
        if (o instanceof PauseTransition) {
            ((PauseTransition) o).stop();
        }
        scene.getProperties().remove(KEY_TIMER);
        scene.getProperties().remove(KEY_INSTALLED);
        scene.getProperties().remove("timeout_seconds_cached");
    }

    private static void goToStart(Scene currentScene) {
        Stage stage = StartPage.getStage();
        if (stage == null) stage = (Stage) currentScene.getWindow();
        if (stage == null) return;

        javafx.scene.layout.Pane startRoot = StartPage.createStartScreen();
        Scene startScene = new Scene(startRoot, 1920, 1080);
        startScene.getStylesheets().add(StartPage.class.getResource("/CSS_Styling/Customer/StartPage/style.css").toExternalForm());

        stage.setScene(startScene);
        stage.setMaximized(true);
        stage.setFullScreen(true);
    }

    private static boolean isKioskScene(Scene scene) {
        for (String s : scene.getStylesheets()) {
            if (s.contains("/CSS_Styling/Customer/StartPage/")) return true;
            if (s.contains("/CSS_Styling/Customer/TakeOut/")) return true;
            if (s.contains("/Menu/")) return true;
            if (s.contains("/CSS_Styling/Customer/Payment/")) return true;
            if (s.contains("/CSS_Styling/Customer/OrderConfirmation/")) return true;
        }
        return false;
    }

    private static boolean isStartPageScene(Scene scene) {
        for (String s : scene.getStylesheets()) {
            if (s.contains("/CSS_Styling/Customer/StartPage/")) return true;
        }
        return false;
    }

    private static boolean isMenuScene(Scene scene) {
        for (String s : scene.getStylesheets()) {
            if (s.contains("/CSS_Styling/Customer/Menu/")) return true;
        }
        return false;
    }

    private static StackPane getRootAsStackPane(Scene scene) {
        if (scene == null) return null;
        if (scene.getRoot() instanceof StackPane) return (StackPane) scene.getRoot();
        StackPane wrapper = new StackPane();
        wrapper.getChildren().add(scene.getRoot());
        scene.setRoot(wrapper);
        return wrapper;
    }
}