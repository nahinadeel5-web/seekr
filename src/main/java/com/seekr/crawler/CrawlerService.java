
package com.seekr.crawler;

import com.seekr.config.SeekrConfig;
import com.seekr.database.PostgresCrawlHistoryRepository;
import com.seekr.database.PostgresDocumentRepository;
import com.seekr.index.ContentHasher;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import com.seekr.parser.HtmlParser;
import com.seekr.parser.ParsedPage;

import java.net.URI;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CrawlerService {

    private final SeekrConfig config;
    private final DocumentRepository repository;

    private final CrawlDependencies.DocumentStore databaseRepository;
    private final CrawlDependencies.CrawlHistoryStore crawlHistoryRepository;

    private final CrawlFrontier frontier;
    private final UrlValidator urlValidator;

    private final CrawlDependencies.RobotsPolicy robotsChecker;
    private final CrawlDependencies.PageLoader pageFetcher;

    private final HtmlParser htmlParser;
    private final ContentHasher contentHasher;

    private final ConcurrentLinkedQueue<Document> changedDocuments;

    private final Object requestThrottleLock = new Object();

    private long lastRequestTime = 0;

    // Production constructor: uses the real PostgreSQL and HTTP components.
    public CrawlerService(
            SeekrConfig config,
            DocumentRepository repository
    ) {

        this(
                config,
                repository,
                createDocumentStore(),
                createCrawlHistoryStore(),
                createRobotsPolicy(config.getUserAgent()),
                createPageLoader(config)
        );
    }

    // Injectable constructor: allows tests to supply fake dependencies.
    public CrawlerService(
            SeekrConfig config,
            DocumentRepository repository,
            CrawlDependencies.DocumentStore databaseRepository,
            CrawlDependencies.CrawlHistoryStore crawlHistoryRepository,
            CrawlDependencies.RobotsPolicy robotsChecker,
            CrawlDependencies.PageLoader pageFetcher
    ) {

        this.config = Objects.requireNonNull(config);
        this.repository = Objects.requireNonNull(repository);

        this.databaseRepository =
                Objects.requireNonNull(databaseRepository);

        this.crawlHistoryRepository =
                Objects.requireNonNull(crawlHistoryRepository);

        this.robotsChecker =
                Objects.requireNonNull(robotsChecker);

        this.pageFetcher =
                Objects.requireNonNull(pageFetcher);

        this.frontier = new CrawlFrontier();
        this.urlValidator = new UrlValidator();

        this.changedDocuments = new ConcurrentLinkedQueue<>();

        this.htmlParser = new HtmlParser();
        this.contentHasher = new ContentHasher();
    }

    private static CrawlDependencies.DocumentStore createDocumentStore() {

        PostgresDocumentRepository database =
                new PostgresDocumentRepository();

        return new CrawlDependencies.DocumentStore() {

            @Override
            public java.util.Optional<Document> findByUrl(String url)
                    throws SQLException {
                return database.findByUrl(url);
            }

            @Override
            public List<Document> findAll() throws SQLException {
                return database.findAll();
            }

            @Override
            public long save(Document document) throws SQLException {
                return database.save(document);
            }
        };
    }

    private static CrawlDependencies.CrawlHistoryStore createCrawlHistoryStore() {

        PostgresCrawlHistoryRepository history =
                new PostgresCrawlHistoryRepository();

        return new CrawlDependencies.CrawlHistoryStore() {

            @Override
            public void save(CrawlResult result) throws SQLException {
                history.save(result);
            }

            @Override
            public void save(
                    String url,
                    String status,
                    Integer statusCode,
                    String errorMessage
            ) throws SQLException {

                history.save(
                        url,
                        status,
                        statusCode,
                        errorMessage,
                        LocalDateTime.now()
                );
            }
        };
    }

    private static CrawlDependencies.RobotsPolicy createRobotsPolicy(
            String userAgent
    ) {

        RobotsChecker checker = new RobotsChecker(userAgent);

        return checker::isAllowed;
    }

    private static CrawlDependencies.PageLoader createPageLoader(
            SeekrConfig config
    ) {

        int timeoutSeconds = Math.max(
                1,
                (config.getConnectionTimeout() + 999) / 1000
        );

        PageFetcher fetcher = new PageFetcher(
                config.getUserAgent(),
                timeoutSeconds
        );

        return fetcher::fetch;
    }

    public int crawl(String seedUrl) {

        if (!urlValidator.isValid(seedUrl)) {
            throw new IllegalArgumentException("Invalid seed URL.");
        }

        changedDocuments.clear();
        frontier.clear();

        loadExistingDocuments();

        String normalizedSeed = urlValidator.normalize(seedUrl);

        URI seedUri = URI.create(normalizedSeed);

        frontier.addUrl(normalizedSeed);

        ExecutorService executor = Executors.newFixedThreadPool(
                config.getWorkerCount()
        );

        CompletionService<Void> completionService =
                new ExecutorCompletionService<>(executor);

        int activeTasks = 0;
        int scheduledPages = 0;

        System.out.println(
                "Starting Seekr crawler with "
                        + config.getWorkerCount()
                        + " workers."
        );

        try {

            while (
                    activeTasks > 0
                            || (frontier.hasNext()
                            && scheduledPages < config.getMaxPages())
            ) {

                while (
                        activeTasks < config.getWorkerCount()
                                && scheduledPages < config.getMaxPages()
                                && frontier.hasNext()
                ) {

                    String currentUrl = frontier.getNextUrl();

                    if (currentUrl == null) {
                        break;
                    }

                    completionService.submit(() -> {

                        processUrl(currentUrl, seedUri);

                        return null;
                    });

                    activeTasks++;
                    scheduledPages++;

                    System.out.println(
                            "Scheduled page "
                                    + scheduledPages
                                    + ": "
                                    + currentUrl
                    );
                }

                if (activeTasks > 0) {

                    try {

                        completionService.take().get();

                    } catch (ExecutionException exception) {

                        Throwable cause = exception.getCause();

                        String errorMessage = cause != null
                                ? cause.getMessage()
                                : exception.getMessage();

                        System.err.println(
                                "Crawler worker failed: " + errorMessage
                        );

                    } finally {

                        activeTasks--;
                    }
                }
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            executor.shutdownNow();

            throw new IllegalStateException(
                    "Crawling was interrupted.",
                    exception
            );

        } finally {

            executor.shutdown();

            try {

                if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }

            } catch (InterruptedException exception) {

                executor.shutdownNow();

                Thread.currentThread().interrupt();
            }
        }

        System.out.println("Crawling completed.");

        System.out.println("Pages scheduled: " + scheduledPages);

        System.out.println(
                "Documents in repository: " + repository.count()
        );

        System.out.println(
                "Documents requiring reindexing: "
                        + changedDocuments.size()
        );

        return repository.count();
    }

    public List<Document> getChangedDocuments() {

        return List.copyOf(
                new ArrayList<>(changedDocuments)
        );
    }

    private void processUrl(
            String currentUrl,
            URI seedUri
    ) {

        if (!robotsChecker.isAllowed(currentUrl)) {

            saveCrawlHistory(
                    currentUrl,
                    "BLOCKED",
                    null,
                    "Disallowed by robots.txt."
            );

            System.out.println("Blocked: " + currentUrl);

            return;
        }

        try {

            waitForRequestSlot();

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Worker interrupted before fetching: " + currentUrl,
                    exception
            );
        }

        CrawlResult result = pageFetcher.fetch(currentUrl);

        if (!result.isSuccessful()) {

            saveCrawlHistory(result);

            System.out.println("Failed: " + currentUrl);

            return;
        }

        ParsedPage page = htmlParser.parse(
                currentUrl,
                result.getHtml()
        );

        String fingerprint = contentHasher.hash(
                page.getTitle() + "\n" + page.getText()
        );

        try {

            Document existingDocument = databaseRepository
                    .findByUrl(page.getUrl())
                    .orElse(null);

            boolean unchanged =
                    existingDocument != null
                            && fingerprint.equals(
                                    existingDocument.getContentHash()
                            );

            if (unchanged) {

                repository.addDocument(existingDocument);

                saveCrawlHistory(
                        page.getUrl(),
                        "UNCHANGED",
                        result.getStatusCode(),
                        null
                );

                System.out.println(
                        "Unchanged, skipped update: " + page.getUrl()
                );

            } else {

                Document document = new Document(
                        0,
                        page.getUrl(),
                        page.getTitle(),
                        page.getText(),
                        fingerprint
                );

                long databaseId = databaseRepository.save(document);

                int documentId = Math.toIntExact(databaseId);

                Document savedDocument = new Document(
                        documentId,
                        page.getUrl(),
                        page.getTitle(),
                        page.getText(),
                        fingerprint
                );

                repository.addDocument(savedDocument);

                changedDocuments.add(savedDocument);

                saveCrawlHistory(result);

                System.out.println(
                        existingDocument == null
                                ? "New document saved: " + page.getUrl()
                                : "Updated changed document: " + page.getUrl()
                );

                System.out.println(
                        "Database document ID: " + documentId
                );
            }

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Could not process document in PostgreSQL: "
                            + currentUrl,
                    exception
            );
        }

        for (String link : page.getLinks()) {

            try {

                if (isSameOrigin(seedUri, URI.create(link))) {
                    frontier.addUrl(link);
                }

            } catch (IllegalArgumentException exception) {

                System.out.println(
                        "Ignoring invalid discovered URL: " + link
                );
            }
        }
    }

    private void waitForRequestSlot() throws InterruptedException {

        synchronized (requestThrottleLock) {

            if (lastRequestTime != 0) {

                long elapsed = System.currentTimeMillis()
                        - lastRequestTime;

                long remainingDelay = 1000 - elapsed;

                if (remainingDelay > 0) {
                    Thread.sleep(remainingDelay);
                }
            }

            lastRequestTime = System.currentTimeMillis();
        }
    }

    private void loadExistingDocuments() {

        try {

            for (Document document : databaseRepository.findAll()) {
                repository.addDocument(document);
            }

            System.out.println(
                    "Loaded existing documents from PostgreSQL: "
                            + repository.count()
            );

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Could not load documents from PostgreSQL.",
                    exception
            );
        }
    }

    private void saveCrawlHistory(CrawlResult result) {

        try {

            crawlHistoryRepository.save(result);

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Could not save crawl history for: "
                            + result.getUrl(),
                    exception
            );
        }
    }

    private void saveCrawlHistory(
            String url,
            String status,
            Integer statusCode,
            String errorMessage
    ) {

        try {

            crawlHistoryRepository.save(
                    url,
                    status,
                    statusCode,
                    errorMessage
            );

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Could not save crawl history for: " + url,
                    exception
            );
        }
    }

    private boolean isSameOrigin(URI first, URI second) {

        return first.getScheme().equalsIgnoreCase(second.getScheme())
                && first.getHost().equalsIgnoreCase(second.getHost())
                && first.getPort() == second.getPort();
    }
}
