package org.example.backend.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/**
 * The AppSettingsDAO class handles database operations related to application settings.
 * Settings are stored as key-value pairs in the database.
 */
public class AppSettingsDAO {

    /**
     * Loads all application settings from the database.
     *
     * @return a map containing all setting keys and values
     */
    public static Map<String, String> loadAll() {

        // SQL query to get all settings
        String sql = "SELECT setting_key, setting_value FROM app_settings";

        // Map to store the settings
        Map<String, String> out = new HashMap<>();

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            // Loop through all rows and store them in the map
            while (rs.next()) {
                out.put(rs.getString("setting_key"),
                        rs.getString("setting_value"));
            }

        } catch (Exception e) {
            // Print error details if loading fails
            e.printStackTrace();
        }

        return out;
    }

    /**
     * Retrieves a single setting value by key.
     * Returns a default value if the setting does not exist.
     *
     * @param key the setting key
     * @param defaultValue value to return if the setting is missing
     * @return the setting value or the default value
     */
    public static String get(String key, String defaultValue) {

        // SQL query to fetch a single setting
        String sql = "SELECT setting_value FROM app_settings WHERE setting_key = ?";

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            // Replace placeholder with the actual key
            ps.setString(1, key);

            try (ResultSet rs = ps.executeQuery()) {
                // If the setting exists, return its value
                if (rs.next()) {
                    return rs.getString(1);
                }
            }

        } catch (Exception e) {
            // Print error details if query fails
            e.printStackTrace();
        }

        // Return default value if not found or error occurred
        return defaultValue;
    }

    /**
     * Inserts a new setting or updates it if it already exists.
     *
     * @param key the setting key
     * @param value the setting value
     */
    public static void upsert(String key, String value) {

        // SQL statement to insert or update a setting
        String sql =
                """
                    INSERT INTO app_settings(setting_key, setting_value)
                    VALUES(?, ?)
                    ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)
                """;

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            // Set key and value (use empty string if value is null)
            ps.setString(1, key);
            ps.setString(2, value == null ? "" : value);

            // Execute insert or update
            ps.executeUpdate();

        } catch (Exception e) {
            // Print error details if operation fails
            e.printStackTrace();
        }
    }

    /**
     * Ensures that default application settings exist in the database.
     * Existing settings are not overwritten.
     */
    public static void ensureDefaults() {

        // SQL statement that inserts default values if they do not exist
        String sql =
                """
                    INSERT IGNORE INTO app_settings (setting_key, setting_value) VALUES
                    ('welcome_title', 'Beställ här'),
                    ('welcome_subtitle', 'Välkommen! Vänligen tryck start för att påbörja din order!'),
                    ('welcome_button', 'Start'),
                    ('timeout_seconds', '30'),
                    ('background_path', '/Bilder/background.png')
                """;

        try (Connection c = DatabaseConnection.getConnection();
             Statement st = c.createStatement()) {

            // Execute the insert for default values
            st.executeUpdate(sql);

        } catch (Exception e) {
            // Print error details if operation fails
            e.printStackTrace();
        }
    }
}