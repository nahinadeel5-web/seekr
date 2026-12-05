
package com.seekr.database;

import com.seekr.model.Document;

public class PostgresDocumentRepositoryTest {

    public static void main(String[] args) {

        try {

            Document document = new Document(
                    0,
                    "https://demo.seekr/database-test",
                    "Seekr Database Test",
                    "This is a test document saved by the Seekr Java search engine. "
                    + "It verifies that crawled webpage content can be stored "
                    + "permanently in PostgreSQL."
            );

            PostgresDocumentRepository repository =
                    new PostgresDocumentRepository();

            long databaseId = repository.save(document);

            System.out.println("Document saved successfully!");
            System.out.println("Database ID: " + databaseId);
            System.out.println("URL: " + document.getUrl());

        } catch (Exception e) {

            System.out.println("Document could not be saved.");
            System.out.println("Reason: " + e.getMessage());

        }
    }
}
