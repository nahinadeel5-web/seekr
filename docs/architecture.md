
# Seekr — System Architecture

## 1. Overview

Seekr is a Java-based search engine that implements its own crawling, text processing, inverted indexing, and document-ranking pipeline.

The application follows a modular architecture. Each major responsibility is separated into a dedicated package, allowing crawling, indexing, persistence, and searching to evolve independently.

## 2. High-Level Architecture

```text
                  APPROVED WEBSITES
                         |
                         v
                  +-------------+
                  | Web Crawler |
                  +-------------+
                         |
              +----------+----------+
              |                     |
              v                     v
         URL Validation        robots.txt
              |                     |
              +----------+----------+
                         |
                         v
                  +-------------+
                  | Page Fetcher|
                  +-------------+
                         |
                         v
                  +-------------+
                  | HTML Parser |
                  +-------------+
                         |
                         v
                  +-----------------+
                  | Text Processing |
                  +-----------------+
                         |
                         v
                  +-----------------+
                  | Inverted Index  |
                  +-----------------+
                         |
                         v
                  +-----------------+
                  | Ranking Engine  |
                  | TF-IDF / BM25   |
                  +-----------------+
                         |
                         v
                  +-----------------+
                  | Search Service  |
                  +-----------------+
                         |
                         v
                  +-----------------+
                  | Spring Boot API |
                  +-----------------+
                         |
                         v
                    JSON RESULTS

             PostgreSQL Persistence
        Documents | Terms | Postings
                  Crawl History
```

## 3. Main Components

### 3.1 Web Crawling

Package: `com.seekr.crawler`

The crawler discovers and retrieves web pages from an approved starting URL.

Responsibilities:

- Validate URLs before fetching.
- Normalize URLs to prevent duplicate discovery.
- Maintain a crawl frontier.
- Check robots.txt rules.
- Fetch HTML pages.
- Restrict discovered links to the seed website's origin.
- Apply request throttling.
- Handle failed requests without terminating the entire crawl.
- Use a controlled worker pool for concurrent crawling.

Important classes:

- `CrawlerService`
- `CrawlFrontier`
- `PageFetcher`
- `RobotsChecker`
- `UrlValidator`
- `CrawlRequest`
- `CrawlResult`

### 3.2 HTML Parsing

Package: `com.seekr.parser`

Jsoup is used to parse HTML documents.

The parser extracts:

- Page title.
- Main textual content.
- Page links.

The extracted information is passed to the text-processing pipeline.

### 3.3 Text Processing

Package: `com.seekr.parser`

Before indexing, document text is normalized.

Processing includes:

1. Tokenization.
2. Lowercase normalization.
3. Removal of unwanted tokens.
4. Stop-word removal.
5. Preparation of processed document data.

This reduces unnecessary variation in searchable terms.

### 3.4 Inverted Index

Package: `com.seekr.index`

Seekr implements its own inverted index using Java collections.

Instead of scanning every document for every query, the index maps terms to the documents containing them.

Conceptually:

```text
java
 ├── Document 1: frequency 3
 ├── Document 2: frequency 1
 └── Document 4: frequency 2

python
 ├── Document 2: frequency 4
 └── Document 3: frequency 1
```

The index stores term-to-document relationships and term frequencies.

Important classes:

- `InvertedIndex`
- `IndexEntry`
- `Posting`
- `TermFrequency`
- `IndexingService`

### 3.5 Search and Ranking

Package: `com.seekr.search`

Seekr supports two ranking strategies.

#### TF-IDF

TF-IDF estimates the importance of a term within a document relative to the document collection.

It combines:

- Term frequency.
- Inverse document frequency.

#### BM25

BM25 ranks documents using term frequency, inverse document frequency, and document-length normalization.

The search service also supports:

- Query processing.
- Title boosting.
- Result sorting.
- Pagination.
- Query-aware text snippets.

### 3.6 Database Persistence

Package: `com.seekr.database`

PostgreSQL stores the persistent search data.

| Table | Responsibility |
|---|---|
| `documents` | Stores crawled documents |
| `terms` | Stores indexed vocabulary |
| `postings` | Stores document-term relationships |
| `crawl_history` | Stores crawl history |

The index can be loaded from PostgreSQL when the application starts. If the saved index is missing or incomplete, Seekr can rebuild it.

Incremental document updates replace the affected document's postings while preserving other documents' index data.

### 3.7 REST API

Package: `com.seekr.api`

Spring Boot exposes the search engine through an HTTP API.

Endpoint:

```http
GET /api/search?q=java&page=1&size=10
```

The API returns:

- Original search query.
- Current page.
- Page size.
- Total results.
- Total pages.
- Pagination indicators.
- Ranked search results.

Input validation and a global exception handler provide structured error responses.

## 4. Data Flow

A typical search-engine workflow follows these stages:

1. A seed URL is submitted to the crawler.
2. The URL is validated and normalized.
3. The crawler checks the website's robots.txt policy.
4. The page is fetched and parsed.
5. Text is normalized and processed.
6. The document is stored in PostgreSQL.
7. Its searchable terms are added to the inverted index.
8. The index is persisted.
9. A user submits a search query.
10. The search service retrieves candidate documents and calculates relevance scores.
11. Results are sorted and paginated.
12. The REST API returns JSON.

## 5. Incremental Indexing

Seekr uses document fingerprints to identify content changes.

When a previously discovered URL is crawled again:

- If its content has not changed, the existing document is retained without unnecessary reindexing.
- If its content has changed, the updated document is saved and marked for reindexing.
- New documents are inserted and indexed.

This avoids rebuilding the entire search index for every document update.

## 6. Concurrency and Crawl Coordination

The crawler uses a fixed-size worker pool and an executor completion service to coordinate concurrent tasks.

The design includes:

- A thread-safe crawl frontier.
- Duplicate URL protection.
- A configurable worker count.
- Shared crawl coordination.
- Controlled request throttling.
- Failure isolation between workers.

These mechanisms allow multiple pages to be processed while maintaining crawl controls.

## 7. Testing Strategy

Seekr includes automated tests covering its core components.

The test suite includes:

- URL validation and normalization.
- Crawl frontier behavior.
- Crawler service behavior.
- robots.txt rule evaluation.
- HTML parsing.
- Text processing.
- Inverted index operations.
- TF-IDF scoring.
- BM25 scoring.
- Search engine persistence and updates.
- REST API validation and responses.

Run all tests:

```powershell
.\mvnw.cmd clean test
```

## 8. Deployment Architecture

Seekr uses Docker Compose to run two services:

```text
              HOST MACHINE
                   |
          +--------+--------+
          |                 |
          v                 v
     SEEKR API          PostgreSQL
     Port 8080          Port 5433
          |                 |
          +--------+--------+
                   |
             Docker Network
```

The application connects to PostgreSQL using the internal Docker service hostname.

A named Docker volume preserves database data across container restarts and recreation.

## 9. Design Principles

The project follows several engineering principles:

- Separation of concerns.
- Modular architecture.
- Reusable components.
- Database transactions for persistent index updates.
- Thread-safe coordination for concurrent crawling.
- Automated testing.
- Responsible web crawling.
- Configuration through environment variables.

## 10. Current Limitations

Seekr is an independently developed search engine with a controlled crawl scope.

Current limitations include:

- Crawling is restricted to the seed website's origin.
- Search quality and performance have not yet been validated against large-scale web search engines.
- Ranking evaluation currently uses a small demonstration corpus.
- The project does not implement distributed crawling or a distributed search index.
- No public-facing search UI is included in the current implementation.

These limitations define useful directions for future development.
