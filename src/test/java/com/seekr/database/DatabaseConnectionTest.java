
package com.seekr.database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;

public class DatabaseConnectionTest {

    public static void main(String[] args) {

        try (Connection connection = DatabaseConnection.getConnection()) {

            DatabaseMetaData metadata = connection.getMetaData();

            System.out.println("Successfully connected to PostgreSQL!");
            System.out.println("Database: " + metadata.getDatabaseProductName());
            System.out.println("Version: " + metadata.getDatabaseProductVersion());
            System.out.println("Connection: " + connection.getCatalog());

        } catch (Exception e) {

            System.out.println("Database connection failed.");
            System.out.println("Reason: " + e.getMessage());

        }
    }
}
