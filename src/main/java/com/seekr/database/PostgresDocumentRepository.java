
package com.seekr.database;

import com.seekr.model.Document;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PostgresDocumentRepository {

    private static final String INSERT_DOCUMENT_SQL = """
            INSERT INTO documents (
                url,
                title,
                content,
                content_hash
            )
            VALUES (?, ?, ?, ?)
            ON CONFLICT (url)
            DO UPDATE SET
                title = EXCLUDED.title,
                content = EXCLUDED.content,
                content_hash = EXCLUDED.content_hash,
                updated_at = CURRENT_TIMESTAMP
            RETURNING id
            """;

    private static final String FIND_BY_URL_SQL = """
            SELECT id, url, title, content, content_hash
            FROM documents
            WHERE url = ?
            """;

    private static final String FIND_BY_ID_SQL = """
            SELECT id, url, title, content, content_hash
            FROM documents
            WHERE id = ?
            """;

    private static final String FIND_ALL_SQL = """
            SELECT id, url, title, content, content_hash
            FROM documents
            ORDER BY id
            """;

    public long save(Document document) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(INSERT_DOCUMENT_SQL)) {

            statement.setString(1, document.getUrl());
            statement.setString(2, document.getTitle());
            statement.setString(3, document.getContent());
            statement.setString(4, document.getContentHash());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getLong("id");
                }

                throw new SQLException(
                        "Saving the document did not return an ID."
                );
            }
        }
    }

    public Optional<Document> findByUrl(String url) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(FIND_BY_URL_SQL)) {

            statement.setString(1, url);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapDocument(resultSet));
                }

                return Optional.empty();
            }
        }
    }

    public Optional<Document> findById(long id) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(FIND_BY_ID_SQL)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapDocument(resultSet));
                }

                return Optional.empty();
            }
        }
    }

    public List<Document> findAll() throws SQLException {

        List<Document> documents = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(FIND_ALL_SQL);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                documents.add(mapDocument(resultSet));
            }
        }

        return documents;
    }

    private Document mapDocument(ResultSet resultSet) throws SQLException {

        return new Document(
                resultSet.getInt("id"),
                resultSet.getString("url"),
                resultSet.getString("title"),
                resultSet.getString("content"),
                resultSet.getString("content_hash")
        );
    }
}
