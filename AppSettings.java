package org.example.backend.uiBackend;

import org.example.backend.database.AppSettingsDAO;

/**
 * Provides access to application UI settings.
 *
 * This class reads and writes configuration values that control
 * texts, timeout behavior, and background images in the UI.
 */
public class AppSettings {

    /**
     * Database keys for application settings.
     */
    private static final String KEY_WELCOME_TITLE = "welcome_title";
    private static final String KEY_WELCOME_SUBTITLE = "welcome_subtitle";
    private static final String KEY_WELCOME_BUTTON = "welcome_button";
    private static final String KEY_TIMEOUT_SECONDS = "timeout_seconds";
    private static final String KEY_BACKGROUND_PATH = "background_path";

    /**
     * Returns the welcome title shown on the start screen.
     */
    public static String getWelcomeTitle() {
        return AppSettingsDAO.get(KEY_WELCOME_TITLE, "Beställ här");
    }

    /**
     * Updates the welcome title shown on the start screen.
     */
    public static void setWelcomeTitle(String v) {
        AppSettingsDAO.upsert(KEY_WELCOME_TITLE, v);
    }

    /**
     * Returns the welcome subtitle shown on the start screen.
     */
    public static String getWelcomeSubtitle() {
        return AppSettingsDAO.get(
                KEY_WELCOME_SUBTITLE,
                "Välkommen! Vänligen tryck start för att påbörja din order!."
        );
    }

    /**
     * Updates the welcome subtitle text.
     */
    public static void setWelcomeSubtitle(String v) {
        AppSettingsDAO.upsert(KEY_WELCOME_SUBTITLE, v);
    }

    /**
     * Returns the text shown on the start button.
     */
    public static String getWelcomeButtonText() {
        return AppSettingsDAO.get(KEY_WELCOME_BUTTON, "Start");
    }

    /**
     * Updates the start button text.
     */
    public static void setWelcomeButtonText(String v) {
        AppSettingsDAO.upsert(KEY_WELCOME_BUTTON, v);
    }

    /**
     * Returns the timeout value in seconds.
     *
     * If parsing fails, a default value is returned.
     */
    public static int getTimeoutSeconds() {
        try {
            return Integer.parseInt(
                    AppSettingsDAO.get(KEY_TIMEOUT_SECONDS, "30")
            );
        } catch (Exception e) {
            // Fallback value if setting is invalid
            return 30;
        }
    }

    /**
     * Updates the timeout value in seconds.
     */
    public static void setTimeoutSeconds(int seconds) {
        AppSettingsDAO.upsert(KEY_TIMEOUT_SECONDS, String.valueOf(seconds));
    }

    /**
     * Returns the background image path for the UI.
     */
    public static String getBackgroundPath() {
        return AppSettingsDAO.get(
                KEY_BACKGROUND_PATH,
                "/Bilder/background.png"
        );
    }

    /**
     * Updates the background image path.
     */
    public static void setBackgroundPath(String path) {
        AppSettingsDAO.upsert(KEY_BACKGROUND_PATH, path);
    }
}