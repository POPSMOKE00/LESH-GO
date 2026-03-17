package org.example.backend.security;

import org.example.backend.database.AdminDAO;

/**
 * Handles administrator authentication.
 *
 * This class acts as a simple wrapper around the database login check
 * and defines security-related limits such as maximum login attempts.
 */
public class AdminAuth {

    /**
     * Maximum number of allowed login attempts.
     */
    private static final int MAX_ATTEMPTS = 3;

    /**
     * Authenticates an admin using username and password.
     *
     * @param username the admin username
     * @param password the admin password
     * @return true if login is successful, false otherwise
     */
    public static boolean authenticate(String username, String password) {
        try {
            // Check credentials against the database
            return AdminDAO.checkAdminLogin(username, password);
        } catch (Exception e) {
            // Log error and deny access on failure
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Returns the maximum number of login attempts allowed.
     *
     * @return maximum allowed attempts
     */
    public static int getMaxAttempts() {
        return MAX_ATTEMPTS;
    }
}