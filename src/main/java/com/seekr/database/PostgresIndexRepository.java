
package com.seekr.database;

import com.seekr.index.InvertedIndex;
import com.seekr.index.IndexEntry;
import com.seekr.index.Posting;
import com.seekr.parser.ProcessedDocument;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;

public class PostgresIndexRepository {

    private static final String CLEAR_POSTINGS_SQL =
            "DELETE FROM postings";

    private static final String CLEAR_TERMS_SQL =
            "DELETE FROM terms";

    private static final String SAVE_TERM_SQL = """
            INSERT INTO terms (term)
            VALUES (?)
            RETURNING id
            """;

    private static final String UPSERT_TERM_SQL = """
            INSERT INTO terms (term)
            VALUES (?)
            ON CONFLICT (term)
            DO UPDATE SET term = EXCLUDED.term
            RETURNING id
            """;

    private static final String SAVE_POSTING_SQL = """
            INSERT INTO postings (
                document_id,
                term_id,
                term_frequency
            )
            VALUES (?, ?, ?)
            """;

    private static final String DELETE_DOCUMENT_POSTINGS_SQL = """
            DELETE FROM postings
            WHERE document_id = ?
            """;

    private static final String DELETE_UNUSED_TERMS_SQL = """
            DELETE FROM terms t
            WHERE NOT EXISTS (
                SELECT 1
                FROM postings p
                WHERE p.term_id = t.id
            )
            """;

    private static final String LOAD_INDEX_SQL = """
            SELECT
                t.term,
                p.document_id,
                p.term_frequency
            FROM postings p
            JOIN terms t ON t.id = p.term_id
            ORDER BY t.term, p.document_id
            """;

    public void saveIndex(InvertedIndex invertedIndex)
            throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                try (PreparedStatement clearPostings =
                             connection.prepareStatement(
                                     CLEAR_POSTINGS_SQL
                             )) {

                    clearPostings.executeUpdate();
                }

                try (PreparedStatement clearTerms =
                             connection.prepareStatement(
                                     CLEAR_TERMS_SQL
                             )) {

                    clearTerms.executeUpdate();
                }

                try (
                    PreparedStatement termStatement =
                            connection.prepareStatement(SAVE_TERM_SQL);

                    PreparedStatement postingStatement =
                            connection.prepareStatement(SAVE_POSTING_SQL)
                ) {

                    for (Map.Entry<String, IndexEntry> indexEntry
                            : invertedIndex.getAllEntries().entrySet()) {

                        String term = indexEntry.getKey();

                        long termId;

                        termStatement.setString(1, term);

                        try (ResultSet resultSet =
                                     termStatement.executeQuery()) {

                            if (!resultSet.next()) {
                                throw new SQLException(
                                        "Could not retrieve term ID: " + term
                                );
                            }

                            termId = resultSet.getLong("id");
                        }

                        IndexEntry entry = indexEntry.getValue();

                        for (Posting posting : entry.getPostings()) {

                            postingStatement.setInt(
                                    1,
                                    posting.getDocumentId()
                            );

                            postingStatement.setLong(2, termId);

                            postingStatement.setInt(
                                    3,
                                    posting.getTermFrequency()
                            );

                            postingStatement.addBatch();
                        }

                        postingStatement.executeBatch();
                    }
                }

                connection.commit();

                System.out.println(
                        "Inverted index rebuilt and saved successfully!"
                );

            } catch (SQLException | RuntimeException exception) {

                connection.rollback();
                throw exception;
            }
        }
    }

    public void replaceDocumentIndex(
            ProcessedDocument document
    ) throws SQLException {

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                // Serialize incremental index modifications.
                try (PreparedStatement lockStatement =
                             connection.prepareStatement(
                                     "LOCK TABLE terms, postings "
                                             + "IN SHARE ROW EXCLUSIVE MODE"
                             )) {

                    lockStatement.execute();
                }

                // Remove the document's previous postings.
                try (PreparedStatement deleteStatement =
                             connection.prepareStatement(
                                     DELETE_DOCUMENT_POSTINGS_SQL
                             )) {

                    deleteStatement.setInt(
                            1,
                            document.getDocumentId()
                    );

                    deleteStatement.executeUpdate();
                }

                // Remove terms that are no longer used.
                try (PreparedStatement cleanupStatement =
                             connection.prepareStatement(
                                     DELETE_UNUSED_TERMS_SQL
                             )) {

                    cleanupStatement.executeUpdate();
                }

                // Insert the latest terms and postings.
                try (
                    PreparedStatement termStatement =
                            connection.prepareStatement(UPSERT_TERM_SQL);

                    PreparedStatement postingStatement =
                            connection.prepareStatement(SAVE_POSTING_SQL)
                ) {

                    for (Map.Entry<String, Integer> entry
                            : document.getTermFrequencies().entrySet()) {

                        String term = entry.getKey();

                        int frequency = entry.getValue();

                        long termId;

                        termStatement.setString(1, term);

                        try (ResultSet resultSet =
                                     termStatement.executeQuery()) {

                            if (!resultSet.next()) {
                                throw new SQLException(
                                        "Could not retrieve term ID: " + term
                                );
                            }

                            termId = resultSet.getLong("id");
                        }

                        postingStatement.setInt(
                                1,
                                document.getDocumentId()
                        );

                        postingStatement.setLong(2, termId);

                        postingStatement.setInt(3, frequency);

                        postingStatement.executeUpdate();
                    }
                }

                connection.commit();

            } catch (SQLException | RuntimeException exception) {

                connection.rollback();
                throw exception;
            }
        }
    }

    public InvertedIndex loadIndex() throws SQLException {

        InvertedIndex invertedIndex = new InvertedIndex();

        try (
            Connection connection =
                    DatabaseConnection.getConnection();

            PreparedStatement statement =
                    connection.prepareStatement(LOAD_INDEX_SQL);

            ResultSet resultSet = statement.executeQuery()
        ) {

            while (resultSet.next()) {

                String term = resultSet.getString("term");

                int documentId =
                        Math.toIntExact(
                                resultSet.getLong("document_id")
                        );

                int termFrequency =
                        resultSet.getInt("term_frequency");

                invertedIndex.addTerm(
                        term,
                        documentId,
                        termFrequency
                );
            }
        }

        return invertedIndex;
    }
}
