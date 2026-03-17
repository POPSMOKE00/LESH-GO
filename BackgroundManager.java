package org.example.backend.uiBackend;

import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import java.io.File;

public class BackgroundManager {

    public static void applyToScene(Scene scene) {
        if (scene == null) return;
        if (!(scene.getRoot() instanceof Region)) return;
        applyToRegion((Region) scene.getRoot());
    }

    public static void applyToRegion(Region root) {
        if (root == null) return;

        String p = AppSettings.getBackgroundPath();
        Image img = loadImageFromProjectBilder(p);

        if (img == null) {
            img = loadImageFromProjectBilder("/Bilder/background.png");
        }

        if (img == null) return;

        BackgroundImage bgImage = new BackgroundImage(
                img,
                BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT,
                BackgroundPosition.CENTER,
                new BackgroundSize(100, 100, true, true, false, true)
        );

        root.setBackground(new Background(bgImage));
    }

    private static Image loadImageFromProjectBilder(String resourcePath) {
        if (resourcePath == null || resourcePath.isBlank()) return null;

        try {
            File f = new File("src/main/resources" + resourcePath);
            if (f.exists()) return new Image(f.toURI().toString(), true);
        } catch (Exception ignored) {}

        return null;
    }
}
