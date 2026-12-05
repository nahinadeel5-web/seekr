
package com.seekr.crawler;

import com.seekr.model.Document;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CrawlDependencies {

    public interface DocumentStore {

        Optional<Document> findByUrl(String url) throws SQLException;

        List<Document> findAll() throws SQLException;

        long save(Document document) throws SQLException;
    }

    public interface CrawlHistoryStore {

        void save(CrawlResult result) throws SQLException;

        void save(
                String url,
                String status,
                Integer statusCode,
                String errorMessage
        ) throws SQLException;
    }

    public interface RobotsPolicy {

        boolean isAllowed(String pageUrl);
    }

    public interface PageLoader {

        CrawlResult fetch(String url);
    }
}
