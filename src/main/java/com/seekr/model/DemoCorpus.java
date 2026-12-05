
package com.seekr.model;

import com.seekr.database.PostgresDocumentRepository;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DemoCorpus {

    public static Map<String, Integer> addDocuments(
            DocumentRepository repository,
            PostgresDocumentRepository databaseRepository
    ) throws SQLException {

        List<Document> demoDocuments = List.of(

                new Document(
                        0,
                        "https://demo.seekr/java-programming",
                        "Java Programming Guide",
                        """
                        Java is a popular programming language.
                        Java programming is used for backend development,
                        enterprise applications and software engineering.
                        Learning Java helps developers understand
                        object oriented programming.
                        """
                ),

                new Document(
                        0,
                        "https://demo.seekr/python-programming",
                        "Python Programming Guide",
                        """
                        Python is a beginner friendly programming language.
                        Python programming is popular in artificial intelligence,
                        machine learning, automation and data science.
                        Python has a simple syntax.
                        """
                ),

                new Document(
                        0,
                        "https://demo.seekr/java-backend",
                        "Java Backend Development",
                        """
                        Java backend development uses Java to build
                        scalable server applications.
                        Java developers work with databases,
                        APIs, Spring and enterprise software.
                        Backend programming requires problem solving
                        and knowledge of software architecture.
                        """
                ),

                new Document(
                        0,
                        "https://demo.seekr/java-python",
                        "Java vs Python",
                        """
                        Java and Python are popular programming languages.
                        Java is commonly used in enterprise backend systems.
                        Python is widely used in artificial intelligence
                        and machine learning.
                        Both languages are useful for software development.
                        """
                ),

                new Document(
                        0,
                        "https://demo.seekr/coffee",
                        "Coffee Brewing Guide",
                        """
                        Coffee brewing is an art.
                        Different coffee beans produce different flavours.
                        Learn about grinding coffee beans,
                        water temperature and brewing techniques.
                        """
                )
        );

        Map<String, Integer> documentIds = new LinkedHashMap<>();

        for (Document document : demoDocuments) {

            long databaseId = databaseRepository.save(document);

            int documentId = Math.toIntExact(databaseId);

            Document savedDocument = new Document(
                    documentId,
                    document.getUrl(),
                    document.getTitle(),
                    document.getContent()
            );

            repository.addDocument(savedDocument);

            documentIds.put(
                    document.getUrl(),
                    documentId
            );
        }

        return Map.copyOf(documentIds);
    }
}
