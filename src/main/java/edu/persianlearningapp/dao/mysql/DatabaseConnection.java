package edu.persianlearningapp.dao.mysql;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private static String url = "jdbc:mysql://localhost:3306/persian_learning_app_team"
            + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC";
    private static String user = "root";
    private static String password = "";
    private static Connection connection;

    private DatabaseConnection() {
    }

    public static synchronized void configure(String databaseUrl, String databaseUser,
            String databasePassword) throws SQLException {
        close();
        url = databaseUrl;
        user = databaseUser;
        password = databasePassword;
    }

    public static synchronized Connection open() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(url, user, password);
        }
        return connection;
    }

    public static synchronized void close() throws SQLException {
        if (connection != null) {
            connection.close();
            connection = null;
        }
    }
}
