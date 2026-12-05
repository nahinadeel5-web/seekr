
package com.seekr.database;

import com.seekr.index.InvertedIndex;
import com.seekr.index.IndexEntry;
import com.seekr.index.Posting;

import java.util.Map;

public class PostgresIndexRetrievalTest {

    public static void main(String[] args) {

        try {

            PostgresIndexRepository repository =
                    new PostgresIndexRepository();

            System.out.println("Loading index from PostgreSQL...");

            InvertedIndex restoredIndex = repository.loadIndex();

            System.out.println("\nIndex successfully restored!");

            System.out.println(
                    "Unique terms: " +
                    restoredIndex.getUniqueTermCount()
            );

            System.out.println("\n========== RESTORED INDEX ==========");

            for (Map.Entry<String, IndexEntry> entry
                    : restoredIndex.getAllEntries().entrySet()) {

                System.out.println("\nTerm: " + entry.getKey());

                for (Posting posting : entry.getValue().getPostings()) {

                    System.out.println(
                            "Document ID: " + posting.getDocumentId()
                    );

                    System.out.println(
                            "Frequency: " + posting.getTermFrequency()
                    );
                }
            }

            System.out.println("\nRestoration test completed!");

        } catch (Exception e) {

            System.out.println("Index restoration failed.");
            System.out.println("Reason: " + e.getMessage());

            e.printStackTrace();
        }
    }
}
