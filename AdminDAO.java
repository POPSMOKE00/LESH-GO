package org.example.backend.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * The AdminDAO class handles database operations related to administrator users.
 * It is responsible for checking admin login credentials.
 */
public class AdminDAO {

    /**
     * Checks if an administrator exists with the given username and password.
     *
     * @param username the admin username
     * @param password the admin password
     * @return true if the login is valid, false otherwise
     * @throws SQLException if a database error occurs
     */
    public static boolean checkAdminLogin(String username, String password) throws SQLException {

        // SQL query that checks if a matching admin exists
        String sql = "SELECT 1 FROM administrators WHERE username = ? AND password = ? LIMIT 1";

        // Open database connection and prepare statement
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Replace ? placeholders with actual values
            stmt.setString(1, username);
            stmt.setString(2, password);

            // Execute query and check if any row exists
            try (ResultSet rs = stmt.executeQuery()) {
                // If a row is found, the login is valid
                return rs.next();
            }
        }
    }
}