package org.example.backend.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection 
{
    private static final String URL = "jdbc:mysql://localhost:3306/projekt_database?serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // change to your actual password

    /**
     * Creates and returns a new database connection.
     *
     * @return a Connection to the database
     * @throws SQLException if the connection fails
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
