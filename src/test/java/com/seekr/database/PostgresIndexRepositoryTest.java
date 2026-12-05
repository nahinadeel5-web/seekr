
package com.seekr.database;

import com.seekr.index.InvertedIndex;

public class PostgresIndexRepositoryTest {

    public static void main(String[] args) {

        try {

            // Create a fresh in-memory inverted index.
            InvertedIndex invertedIndex = new InvertedIndex();

            // Add terms belonging to our existing database document (ID 1).
            invertedIndex.addTerm("java", 1, 2);
            invertedIndex.addTerm("programming", 1, 1);
            invertedIndex.addTerm("search", 1, 3);
            invertedIndex.addTerm("engine", 1, 1);

            System.out.println("In-memory index created.");
            System.out.println(
                    "Unique terms: " + invertedIndex.getUniqueTermCount()
            );

            // Save the index into PostgreSQL.
            PostgresIndexRepository repository =
                    new PostgresIndexRepository();

            repository.saveIndex(invertedIndex);

            System.out.println("Index persistence test completed.");

        } catch (Exception e) {

            System.out.println("Index persistence test failed.");
            System.out.println("Reason: " + e.getMessage());

            e.printStackTrace();
        }
    }
}
