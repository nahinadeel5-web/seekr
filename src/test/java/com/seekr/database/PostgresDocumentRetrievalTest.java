
package com.seekr.database;

import com.seekr.model.Document;

import java.util.List;
import java.util.Optional;

public class PostgresDocumentRetrievalTest {

    public static void main(String[] args) {

        try {

            PostgresDocumentRepository repository =
                    new PostgresDocumentRepository();

            System.out.println("========== TEST 1: FIND BY URL ==========");

            Optional<Document> byUrl = repository.findByUrl(
                    "https://demo.seekr/database-test"
            );

            if (byUrl.isPresent()) {
                printDocument(byUrl.get());
            } else {
                System.out.println("Document not found by URL.");
            }

            System.out.println("\n========== TEST 2: FIND BY ID ==========");

            Optional<Document> byId = repository.findById(1L);

            if (byId.isPresent()) {
                printDocument(byId.get());
            } else {
                System.out.println("Document not found by ID.");
            }

            System.out.println("\n========== TEST 3: FIND ALL ==========");

            List<Document> documents = repository.findAll();

            System.out.println("Total documents: " + documents.size());

            for (Document document : documents) {
                printDocument(document);
            }

        } catch (Exception e) {

            System.out.println("Retrieval test failed.");
            System.out.println("Reason: " + e.getMessage());

            e.printStackTrace();
        }
    }

    private static void printDocument(Document document) {

        System.out.println("ID: " + document.getId());
        System.out.println("Title: " + document.getTitle());
        System.out.println("URL: " + document.getUrl());
        System.out.println("Content: " + document.getContent());
    }
}
