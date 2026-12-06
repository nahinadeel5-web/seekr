
package com.seekr.crawler;

import com.seekr.config.SeekrConfig;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import com.seekr.search.SearchEngine;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(
        name = "seekr.crawl.enabled",
        havingValue = "true"
)
public class JavaDocsCrawlRunner implements ApplicationRunner {

    private static final String SEED_URL =
        "https://books.toscrape.com/";

    private final SearchEngine searchEngine;

    public JavaDocsCrawlRunner(SearchEngine searchEngine) {
        this.searchEngine = searchEngine;
    }

    @Override
    public void run(ApplicationArguments args) {

        System.out.println("================================");
        System.out.println("      SEEKR JAVA DOCS CRAWL");
        System.out.println("================================");

        SeekrConfig config = new SeekrConfig(
                10,
                5000,
                "SeekrBot/1.0",
                1
        );

        CrawlerService crawler = new CrawlerService(
                config,
                new DocumentRepository()
        );

        System.out.println("Starting controlled crawl: " + SEED_URL);

        crawler.crawl(SEED_URL);

        List<Document> changedDocuments =
                crawler.getChangedDocuments();

        System.out.println(
                "Pages requiring indexing: " + changedDocuments.size()
        );

        for (Document document : changedDocuments) {
            searchEngine.updateDocument(document);
        }

        System.out.println("Incremental indexing completed.");
        System.out.println("================================");
    }
}
