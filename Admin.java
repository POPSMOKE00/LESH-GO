package org.example.backend.coreLogic;

/**
 * The Admin class represents an administrator user in the system.
 * It stores basic login information such as username and password.
 */
public class Admin {

    /**
     * Creates a new Admin object with a username and a password.
     *
     * @param userName the name used to log in
     * @param password the secret password used to log in
     */
    public Admin(String userName, String password) {
        this.userName = userName;
        this.password = password;
    }

    /**
     * The username of the admin.
     * This is used to identify the admin.
     */
    private String userName;

    /**
     * The password of the admin.
     * This is used for authentication.
     */
    private String password;

    /**
     * Returns the username of the admin.
     *
     * @return the admin's username
     */
    public String getUserName() {
        return userName;
    }

    /**
     * Returns the password of the admin.
     *
     * @return the admin's password
     */
    public String getPassword() {
        return password;
    }
}