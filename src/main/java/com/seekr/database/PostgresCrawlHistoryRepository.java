
package com.seekr.database;

import com.seekr.crawler.CrawlResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class PostgresCrawlHistoryRepository {

    private static final String INSERT_CRAWL_SQL = """
            INSERT INTO crawl_history (
                url,
                status,
                http_status_code,
                error_message,
                crawled_at
            )
            VALUES (?, ?, ?, ?, ?)
            """;

    public void save(CrawlResult result) throws SQLException {

        String status = result.isSuccessful()
                ? "SUCCESS"
                : "FAILED";

        save(
                result.getUrl(),
                status,
                result.getStatusCode(),
                result.getErrorMessage(),
                result.getCrawledAt()
        );
    }

    public void save(
            String url,
            String status,
            Integer statusCode,
            String errorMessage,
            LocalDateTime crawledAt
    ) throws SQLException {

        try (
            Connection connection =
                    DatabaseConnection.getConnection();

            PreparedStatement statement =
                    connection.prepareStatement(INSERT_CRAWL_SQL)
        ) {

            statement.setString(1, url);
            statement.setString(2, status);

            if (statusCode == null || statusCode <= 0) {
                statement.setNull(
                        3,
                        java.sql.Types.INTEGER
                );
            } else {
                statement.setInt(3, statusCode);
            }

            statement.setString(4, errorMessage);

            statement.setTimestamp(
                    5,
                    Timestamp.valueOf(crawledAt)
            );

            statement.executeUpdate();
        }
    }
}
