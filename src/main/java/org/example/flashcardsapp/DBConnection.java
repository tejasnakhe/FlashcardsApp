package org.example.flashcardsapp;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/FlashCards";
    private static final String USER = "root";
    private static final String PASSWORD = "mysqllog123*";

    private static Connection jdbcconn;

    public static Connection getConnection() {
        if (jdbcconn == null) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");

                System.out.println("Connecting to database...");
                jdbcconn = DriverManager.getConnection(URL, USER, PASSWORD);
                System.out.println("Connection established");
                jdbcconn.setAutoCommit(false);
            } catch (SQLException | ClassNotFoundException ex) {
                System.out.println("Exception caught in Query");
            }
        }
        return jdbcconn;
    }
}
