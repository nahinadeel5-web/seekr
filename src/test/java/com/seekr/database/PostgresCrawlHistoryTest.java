
package com.seekr.database;

import com.seekr.crawler.CrawlResult;

public class PostgresCrawlHistoryTest {

    public static void main(String[] args) {

        try {

            CrawlResult result = new CrawlResult(
                    "https://example.com/seekr-test",
                    200,
                    "<html><body>Seekr test page</body></html>",
                    null
            );

            PostgresCrawlHistoryRepository repository =
                    new PostgresCrawlHistoryRepository();

            repository.save(result);

            System.out.println("========== CRAWL TEST ==========");
            System.out.println("URL: " + result.getUrl());
            System.out.println("Status code: " + result.getStatusCode());
            System.out.println("Successful: " + result.isSuccessful());
            System.out.println("Crawled at: " + result.getCrawledAt());

        } catch (Exception e) {

            System.out.println("Crawl history test failed.");
            System.out.println("Reason: " + e.getMessage());

            e.printStackTrace();
        }
    }
}
