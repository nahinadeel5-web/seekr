
package com.seekr.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:postgresql://localhost:5432/seekr_db";

    private static final String DEFAULT_USER = "postgres";

    public static Connection getConnection() throws SQLException {

        String url = System.getenv("SEEKR_DB_URL");
        String user = System.getenv("SEEKR_DB_USER");
        String password = System.getenv("SEEKR_DB_PASSWORD");

        if (url == null || url.isBlank()) {
            url = DEFAULT_URL;
        }

        if (user == null || user.isBlank()) {
            user = DEFAULT_USER;
        }

        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "SEEKR_DB_PASSWORD environment variable is not set."
            );
        }

        return DriverManager.getConnection(url, user, password);
    }
}
