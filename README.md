
# Seekr — A Search Engine Built from Scratch

Seekr is an independent search engine built with Java. It crawls permitted web pages, processes their content, creates its own inverted index, and retrieves relevant documents using information retrieval and ranking algorithms.

The project explores the core engineering behind search engines, including web crawling, text processing, indexing, ranking, persistence, and REST API development.

## Features

- **Web crawling:** Fetches HTML pages from approved websites.
- **Responsible crawling:** Checks `robots.txt`, respects crawl restrictions, and applies request throttling.
- **HTML parsing:** Extracts page titles, text, and links.
- **Text processing:** Tokenization, normalization, and stop-word removal.
- **Inverted index:** Maps terms to documents and their term frequencies.
- **Search ranking:** Implements TF-IDF and BM25.
- **Search results:** Provides relevance scores, snippets, and pagination.
- **Incremental indexing:** Detects changed documents and updates their index.
- **PostgreSQL persistence:** Stores documents, terms, postings, and crawl history.
- **REST API:** Exposes search functionality through Spring Boot.
- **Concurrent crawling:** Uses a controlled worker pool.
- **Automated testing:** Includes tests for crawling, parsing, indexing, ranking, and API behavior.
- **Docker deployment:** Runs the API and PostgreSQL using Docker Compose.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 runtime / Java 24 source | Core application |
| Maven | Build and dependency management |
| Jsoup | HTML parsing |
| Spring Boot | REST API |
| PostgreSQL | Persistent storage |
| JUnit 5 / Spring Boot Test | Automated testing |
| Docker | Containerization |
| Docker Compose | Multi-container deployment |

## Architecture

```text
                 Approved Websites
                         |
                         v
                  Web Crawler
                         |
              robots.txt and URL checks
                         |
                         v
                    HTML Parser
                         |
                         v
                  Text Processing
                         |
                         v
                   Inverted Index
                         |
                 TF-IDF / BM25
                         |
                         v
                   Search Engine
                         |
                    Spring Boot
                      REST API
                         |
                         v
                  Search Results
```

PostgreSQL persists documents, terms, postings, and crawl history. The search index can be loaded from the database when the application starts.

## Project Structure

```text
seekr/
├── src/
│   ├── main/
│   │   ├── java/com/seekr/
│   │   │   ├── api/
│   │   │   ├── config/
│   │   │   ├── crawler/
│   │   │   ├── database/
│   │   │   ├── index/
│   │   │   ├── model/
│   │   │   ├── parser/
│   │   │   ├── performance/
│   │   │   └── search/
│   │   └── resources/db/
│   │       └── schema.sql
│   └── test/
│       └── java/com/seekr/
├── docs/
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── .gitignore
├── .env.example
├── mvnw
├── mvnw.cmd
└── pom.xml
```

## Getting Started

### Prerequisites

- Java 25 JDK
- Docker Desktop with Docker Compose
- Git

The Maven Wrapper is included, so a separate Maven installation is not required.

### 1. Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/seekr.git
cd seekr
```

Replace `YOUR_USERNAME` with your GitHub username after publishing the repository.

### 2. Configure environment variables

Create a local `.env` file using `.env.example` as a reference.

Set your PostgreSQL password:

```env
SEEKR_DB_PASSWORD=your-local-database-password
```

Never commit `.env` or real credentials.

### 3. Build the application

On Windows PowerShell:

```powershell
.\mvnw.cmd clean package
```

### 4. Start the application

Build the Docker image:

```powershell
docker build -t seekr:local .
```

Start both containers:

```powershell
docker compose up -d
```

Check their status:

```powershell
docker compose ps
```

The API is available at:

```text
http://localhost:8080
```

## Search API

### Endpoint

```http
GET /api/search
```

### Query parameters

| Parameter | Description | Default |
|---|---|---|
| `q` | Search query | Required |
| `page` | Page number (minimum 1) | 1 |
| `size` | Results per page (1–50) | 10 |

### Example request

```http
GET http://localhost:8080/api/search?q=java
```

### Example with pagination

```http
GET http://localhost:8080/api/search?q=java&page=1&size=2
```

### Example response

```json
{
  "query": "java",
  "currentPage": 1,
  "pageSize": 10,
  "totalResults": 4,
  "totalPages": 1,
  "hasNextPage": false,
  "hasPreviousPage": false,
  "results": []
}
```

The `results` array contains the matching documents, including their URLs, titles, relevance scores, and snippets.

Invalid or missing query parameters return structured JSON error responses.

## Search Algorithms

Seekr implements two ranking approaches:

### TF-IDF

Term Frequency–Inverse Document Frequency estimates how important a term is to a document relative to the collection.

### BM25

BM25 improves relevance scoring by considering term frequency, inverse document frequency, and document length normalization.

Both ranking strategies are available to the search engine.

## Database

Seekr uses PostgreSQL to persist:

- `documents` — crawled document information.
- `terms` — indexed vocabulary.
- `postings` — document-term relationships and frequencies.
- `crawl_history` — crawl activity records.

The database schema is located at:

```text
src/main/resources/db/schema.sql
```

## Testing

Run the complete automated test suite:

```powershell
.\mvnw.cmd clean test
```

The project currently has **102 passing automated tests**.

Test coverage includes:

- URL validation and normalization.
- Crawl frontier behavior.
- Crawler service behavior.
- robots.txt rules and caching.
- HTML parsing.
- Text processing.
- Inverted index operations.
- TF-IDF and BM25 scoring.
- Search results and pagination.
- Search engine persistence and updates.
- REST API validation and responses.

## Docker Commands

View running containers:

```powershell
docker compose ps
```

View application logs:

```powershell
docker compose logs -f app
```

View database logs:

```powershell
docker compose logs -f db
```

Stop the containers:

```powershell
docker compose down
```

The named PostgreSQL volume preserves database data when containers are stopped.

## Responsible Crawling

Seekr is designed for responsible crawling.

It checks website crawling policies, restricts crawling to the seed website's origin, applies request throttling, and does not attempt to bypass access restrictions.

Only crawl websites that permit your intended access.

## Current Scope and Future Improvements

Potential areas for further development:

- More comprehensive search evaluation.
- Improved ranking and relevance tuning.
- Search filters and additional query operators.
- Better monitoring and crawl statistics.
- Larger-scale performance benchmarking.
- A user-facing search interface.

## Project Status

Seekr has implemented its core crawling, indexing, ranking, persistence, API, testing, and Docker deployment workflows.

This is an independent engineering project built to explore how search engines work internally.

## Author

**Nahin Adeel**

GitHub: [Your GitHub Profile](https://github.com/YOUR_USERNAME)

LinkedIn: [Your LinkedIn Profile](https://www.linkedin.com/)
