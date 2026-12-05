
package com.seekr.crawler;

import com.seekr.config.SeekrConfig;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class CrawlerServiceTest {

    private static final String TEST_URL =
            "https://example.test/";

    private static final String TEST_HTML =
            """
            <html>
                <head>
                    <title>Seekr Test Page</title>
                </head>
                <body>
                    <h1>Java Search Engine</h1>
                    <p>This page contains useful Java programming content.</p>
                </body>
            </html>
            """;

    private SeekrConfig createConfig(int maxPages) {
        return createConfig(maxPages, 1);
    }

    private SeekrConfig createConfig(int maxPages, int workerCount) {
        return new SeekrConfig(
                maxPages,
                1000,
                "SeekrTestBot",
                workerCount
        );
    }

    private String createHtml(String title, String links) {
        return """
                <html>
                    <head><title>%s</title></head>
                    <body>
                        <p>Java search engine testing content.</p>
                        %s
                    </body>
                </html>
                """.formatted(title, links);
    }

    @Test
    void successfulCrawlShouldSaveDocument() {

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        AtomicInteger fetchCalls = new AtomicInteger();

        CrawlDependencies.PageLoader loader = url -> {
            fetchCalls.incrementAndGet();

            return new CrawlResult(url, 200, TEST_HTML, null);
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(1),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(1, documentCount);
        assertEquals(1, repository.count());
        assertEquals(1, database.documents.size());
        assertEquals(1, fetchCalls.get());

        Document savedDocument = repository
                .findByUrl(TEST_URL)
                .orElseThrow();

        assertEquals("Seekr Test Page", savedDocument.getTitle());

        assertTrue(
                savedDocument.getContent().contains("Java Search Engine")
        );

        assertNotNull(savedDocument.getContentHash());

        assertEquals(1, crawler.getChangedDocuments().size());
        assertEquals("SUCCESS", history.statuses.get(0));
    }

    @Test
    void robotsBlockedPageShouldNotBeFetched() {

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        AtomicInteger fetchCalls = new AtomicInteger();

        CrawlDependencies.PageLoader loader = url -> {
            fetchCalls.incrementAndGet();

            return new CrawlResult(url, 200, TEST_HTML, null);
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(1),
                repository,
                database,
                history,
                url -> false,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(0, documentCount);
        assertEquals(0, fetchCalls.get());
        assertEquals(0, repository.count());
        assertTrue(crawler.getChangedDocuments().isEmpty());

        assertEquals("BLOCKED", history.statuses.get(0));
    }

    @Test
    void failedHttpRequestShouldNotSaveDocument() {

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        AtomicInteger fetchCalls = new AtomicInteger();

        CrawlDependencies.PageLoader loader = url -> {
            fetchCalls.incrementAndGet();

            return new CrawlResult(
                    url,
                    503,
                    null,
                    "Test server unavailable."
            );
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(1),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(0, documentCount);
        assertEquals(1, fetchCalls.get());
        assertEquals(0, repository.count());
        assertEquals(0, database.documents.size());
        assertTrue(crawler.getChangedDocuments().isEmpty());

        assertEquals("FAILED", history.statuses.get(0));
    }

    @Test
    void sameCrawlerShouldSupportMultipleCrawlSessions() {

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        AtomicInteger fetchCalls = new AtomicInteger();

        CrawlDependencies.PageLoader loader = url -> {
            fetchCalls.incrementAndGet();

            return new CrawlResult(url, 200, TEST_HTML, null);
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(1),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int firstCount = crawler.crawl(TEST_URL);

        assertEquals(1, firstCount);
        assertEquals(1, crawler.getChangedDocuments().size());

        int secondCount = crawler.crawl(TEST_URL);

        assertEquals(1, secondCount);
        assertEquals(1, repository.count());
        assertEquals(1, database.documents.size());
        assertEquals(2, fetchCalls.get());

        assertTrue(crawler.getChangedDocuments().isEmpty());

        assertEquals("SUCCESS", history.statuses.get(0));
        assertEquals("UNCHANGED", history.statuses.get(1));
    }

    @Test
    void crawlerShouldFollowSameOriginLinks() {

        String childUrl = "https://example.test/about";

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        List<String> fetchedUrls = new ArrayList<>();

        CrawlDependencies.PageLoader loader = url -> {
            fetchedUrls.add(url);

            String html = url.equals(TEST_URL)
                    ? createHtml(
                            "Home",
                            "<a href='/about'>About</a>"
                    )
                    : createHtml("About", "");

            return new CrawlResult(url, 200, html, null);
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(2),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(2, documentCount);
        assertEquals(2, fetchedUrls.size());

        assertTrue(fetchedUrls.contains(TEST_URL));
        assertTrue(fetchedUrls.contains(childUrl));
    }

    @Test
    void crawlerShouldIgnoreExternalDomainLinks() {

        String externalUrl = "https://other-site.test/page";

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        List<String> fetchedUrls = new ArrayList<>();

        CrawlDependencies.PageLoader loader = url -> {
            fetchedUrls.add(url);

            String html = createHtml(
                    "Home",
                    "<a href='" + externalUrl + "'>External</a>"
            );

            return new CrawlResult(url, 200, html, null);
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(5),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(1, documentCount);
        assertEquals(1, fetchedUrls.size());

        assertTrue(fetchedUrls.contains(TEST_URL));
        assertFalse(fetchedUrls.contains(externalUrl));
    }

    @Test
    void crawlerShouldFetchSharedDestinationOnlyOnce() {

        String firstChild = "https://example.test/first";
        String secondChild = "https://example.test/second";
        String sharedChild = "https://example.test/shared";

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        Map<String, AtomicInteger> fetchCounts =
                new ConcurrentHashMap<>();

        CrawlDependencies.PageLoader loader = url -> {

            fetchCounts.computeIfAbsent(
                    url,
                    ignored -> new AtomicInteger()
            ).incrementAndGet();

            String html;

            if (url.equals(TEST_URL)) {

                html = createHtml(
                        "Home",
                        """
                        <a href='/first'>First</a>
                        <a href='/second'>Second</a>
                        """
                );

            } else if (url.equals(firstChild)) {

                html = createHtml(
                        "First",
                        "<a href='/shared'>Shared</a>"
                );

            } else if (url.equals(secondChild)) {

                html = createHtml(
                        "Second",
                        "<a href='/shared'>Shared</a>"
                );

            } else {

                html = createHtml("Shared", "");
            }

            return new CrawlResult(url, 200, html, null);
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(4),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(4, documentCount);

        assertEquals(1, fetchCounts.get(TEST_URL).get());
        assertEquals(1, fetchCounts.get(firstChild).get());
        assertEquals(1, fetchCounts.get(secondChild).get());
        assertEquals(1, fetchCounts.get(sharedChild).get());

        assertEquals(4, fetchedTotal(fetchCounts));
    }

    @Test
    void crawlerShouldContinueAfterWorkerFailure() {

        String failingUrl = "https://example.test/failing";
        String workingUrl = "https://example.test/working";

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        AtomicInteger fetchCalls = new AtomicInteger();

        CrawlDependencies.PageLoader loader = url -> {

            fetchCalls.incrementAndGet();

            if (url.equals(failingUrl)) {
                throw new IllegalStateException(
                        "Simulated unexpected worker failure."
                );
            }

            String html = url.equals(TEST_URL)
                    ? createHtml(
                            "Home",
                            """
                            <a href='/failing'>Failing</a>
                            <a href='/working'>Working</a>
                            """
                    )
                    : createHtml("Working", "");

            return new CrawlResult(url, 200, html, null);
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(3),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(2, documentCount);
        assertEquals(3, fetchCalls.get());

        assertTrue(
                repository.findByUrl(TEST_URL).isPresent()
        );

        assertTrue(
                repository.findByUrl(workingUrl).isPresent()
        );

        assertFalse(
                repository.findByUrl(failingUrl).isPresent()
        );

        assertEquals(2, crawler.getChangedDocuments().size());
    }

    @Test
    void crawlerShouldProcessPagesConcurrently() {

        String firstChild = "https://example.test/first";
        String secondChild = "https://example.test/second";

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        CountDownLatch bothChildrenStarted = new CountDownLatch(2);

        AtomicInteger activeChildren = new AtomicInteger();
        AtomicInteger maximumConcurrentChildren = new AtomicInteger();

        CrawlDependencies.PageLoader loader = url -> {

            if (url.equals(TEST_URL)) {

                return new CrawlResult(
                        url,
                        200,
                        createHtml(
                                "Home",
                                """
                                <a href='/first'>First</a>
                                <a href='/second'>Second</a>
                                """
                        ),
                        null
                );
            }

            int active = activeChildren.incrementAndGet();

            maximumConcurrentChildren.updateAndGet(
                    previous -> Math.max(previous, active)
            );

            try {

                bothChildrenStarted.countDown();

                boolean bothStarted = bothChildrenStarted.await(
                        5,
                        TimeUnit.SECONDS
                );

                if (!bothStarted) {
                    throw new IllegalStateException(
                            "Both child pages did not start concurrently."
                    );
                }

                return new CrawlResult(
                        url,
                        200,
                        createHtml("Child Page", ""),
                        null
                );

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

                throw new IllegalStateException(
                        "Concurrent test interrupted.",
                        exception
                );

            } finally {

                activeChildren.decrementAndGet();
            }
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(3, 2),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(3, documentCount);

        assertTrue(repository.findByUrl(TEST_URL).isPresent());
        assertTrue(repository.findByUrl(firstChild).isPresent());
        assertTrue(repository.findByUrl(secondChild).isPresent());

        assertEquals(2, maximumConcurrentChildren.get());
        assertEquals(3, crawler.getChangedDocuments().size());
    }

    @Test
    void crawlerShouldRespectMaximumPageLimit() {

        DocumentRepository repository = new DocumentRepository();
        FakeDocumentStore database = new FakeDocumentStore();
        FakeHistoryStore history = new FakeHistoryStore();

        AtomicInteger fetchCalls = new AtomicInteger();

        CrawlDependencies.PageLoader loader = url -> {

            fetchCalls.incrementAndGet();

            String html = url.equals(TEST_URL)
                    ? createHtml(
                            "Home",
                            """
                            <a href='/page-one'>Page One</a>
                            <a href='/page-two'>Page Two</a>
                            <a href='/page-three'>Page Three</a>
                            <a href='/page-four'>Page Four</a>
                            <a href='/page-five'>Page Five</a>
                            """
                    )
                    : createHtml("Child Page", "");

            return new CrawlResult(url, 200, html, null);
        };

        CrawlerService crawler = new CrawlerService(
                createConfig(3, 2),
                repository,
                database,
                history,
                url -> true,
                loader
        );

        int documentCount = crawler.crawl(TEST_URL);

        assertEquals(3, documentCount);
        assertEquals(3, fetchCalls.get());
        assertEquals(3, repository.count());
        assertEquals(3, crawler.getChangedDocuments().size());
    }

    private int fetchedTotal(
            Map<String, AtomicInteger> fetchCounts
    ) {
        return fetchCounts.values()
                .stream()
                .mapToInt(AtomicInteger::get)
                .sum();
    }

    private static class FakeDocumentStore
            implements CrawlDependencies.DocumentStore {

        private final Map<String, Document> documents =
                new ConcurrentHashMap<>();

        private final AtomicLong nextId = new AtomicLong(1);

        @Override
        public Optional<Document> findByUrl(String url) {
            return Optional.ofNullable(documents.get(url));
        }

        @Override
        public List<Document> findAll() {
            return new ArrayList<>(documents.values());
        }

        @Override
        public long save(Document document) throws SQLException {

            long id = nextId.getAndIncrement();

            Document savedDocument = new Document(
                    (int) id,
                    document.getUrl(),
                    document.getTitle(),
                    document.getContent(),
                    document.getContentHash()
            );

            documents.put(document.getUrl(), savedDocument);

            return id;
        }
    }

    private static class FakeHistoryStore
            implements CrawlDependencies.CrawlHistoryStore {

        private final List<String> statuses =
                java.util.Collections.synchronizedList(
                        new ArrayList<>()
                );

        @Override
        public void save(CrawlResult result) {
            statuses.add(
                    result.isSuccessful() ? "SUCCESS" : "FAILED"
            );
        }

        @Override
        public void save(
                String url,
                String status,
                Integer statusCode,
                String errorMessage
        ) {
            statuses.add(status);
        }
    }
}
