
package com.seekr.config;

import com.seekr.database.PostgresDocumentRepository;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import com.seekr.search.SearchEngine;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.sql.SQLException;

@Configuration
public class SearchEngineConfig {

    @Bean
    public SearchEngine searchEngine() {

        DocumentRepository repository =
                new DocumentRepository();

        PostgresDocumentRepository databaseRepository =
                new PostgresDocumentRepository();

        SearchEngine searchEngine =
                new SearchEngine(repository);

        try {

            for (Document document : databaseRepository.findAll()) {
                repository.addDocument(document);
            }

            // Load the saved index, or build a new one if necessary.
            searchEngine.loadOrBuildIndex();

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Could not initialize Seekr from PostgreSQL.",
                    exception
            );
        }

        return searchEngine;
    }
}
