package org.example.flashcardsapp;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    private static final String URL = "jdbc:sqlite:Flashcards.db";
    private static Connection jdbcconn;

    public static Connection getConnection() {
        if (jdbcconn == null) {
            try {
                Class.forName("org.sqlite.JDBC");  // Load SQLite Driver
                System.out.println("Connecting to SQLite database...");
                jdbcconn = DriverManager.getConnection(URL);
                System.out.println("Connection established");
                jdbcconn.setAutoCommit(false);  // Optional: SQLite supports auto-commit by default
            } catch (ClassNotFoundException | SQLException ex) {
                System.out.println("Exception caught in Query: " + ex.getMessage());
            }
        }
        return jdbcconn;
    }
}