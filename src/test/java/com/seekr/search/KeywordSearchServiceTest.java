
package com.seekr.search;

import com.seekr.index.IndexingService;
import com.seekr.index.InvertedIndex;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import com.seekr.parser.DocumentProcessor;
import com.seekr.parser.ProcessedDocument;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class KeywordSearchServiceTest {

    @Test
    void shouldFindDocumentsContainingSearchTerm() {

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/java",
                        "Java Programming",
                        "Java is a popular programming language."
                ),
                new Document(
                        2,
                        "https://example.test/python",
                        "Python Programming",
                        "Python is used for data science."
                )
        );

        List<SearchResult> results =
                fixture.searchService.search("java");

        assertEquals(1, results.size());
        assertEquals(1, results.get(0).getDocumentId());
    }

    @Test
    void shouldReturnEmptyResultsForInvalidOrUnmatchedQueries() {

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/java",
                        "Java Guide",
                        "Java programming language."
                )
        );

        assertTrue(
                fixture.searchService.search(null).isEmpty()
        );

        assertTrue(
                fixture.searchService.search("").isEmpty()
        );

        assertTrue(
                fixture.searchService.search("   ").isEmpty()
        );

        assertTrue(
                fixture.searchService.search("unmatchedterm").isEmpty()
        );
    }

    @Test
    void shouldGiveHigherRankingToTitleMatches() {

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/title-match",
                        "Nebula Guide",
                        "A nebula is a cloud of gas and dust in space."
                ),
                new Document(
                        2,
                        "https://example.test/content-match",
                        "Astronomy Guide",
                        "A nebula is a cloud of gas and dust in space."
                )
        );

        List<SearchResult> results =
                fixture.searchService.search("nebula");

        assertEquals(2, results.size());

        assertEquals(
                1,
                results.get(0).getDocumentId(),
                "The document containing the query term in its title should rank first."
        );

        assertTrue(
                results.get(0).getScore() > results.get(1).getScore()
        );
    }

    @Test
    void shouldUseBm25AsDefaultRankingStrategy() {

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/one",
                        "Programming Guide",
                        "Java is a programming language."
                )
        );

        assertEquals(
                RankingStrategy.BM25,
                fixture.searchService.getRankingStrategy()
        );
    }

    @Test
    void shouldAllowSwitchingBetweenRankingStrategies() {

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/one",
                        "Programming Guide",
                        "Java is a programming language."
                )
        );

        double bm25Score =
                fixture.searchService.search("java")
                        .get(0)
                        .getScore();

        fixture.searchService.setRankingStrategy(
                RankingStrategy.TF_IDF
        );

        assertEquals(
                RankingStrategy.TF_IDF,
                fixture.searchService.getRankingStrategy()
        );

        double tfIdfScore =
                fixture.searchService.search("java")
                        .get(0)
                        .getScore();

        assertNotEquals(bm25Score, tfIdfScore);
    }

    @Test
    void shouldRejectNullRankingStrategy() {

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/one",
                        "Programming Guide",
                        "Java is a programming language."
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> fixture.searchService.setRankingStrategy(null)
        );
    }

    @Test
    void shouldCreateSnippetContainingSearchTerm() {

        String content =
                "Astronomy is the scientific study of celestial objects. "
                .repeat(15)
                + "A nebula is a large cloud of gas and dust in space. "
                + "Scientists study nebulae to understand how stars form.";

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/nebula",
                        "Astronomy",
                        content
                )
        );

        List<SearchResult> results =
                fixture.searchService.search("nebula");

        assertEquals(1, results.size());

        String snippet = results.get(0).getSnippet();

        assertNotNull(snippet);
        assertFalse(snippet.isBlank());
        assertTrue(
                snippet.toLowerCase().contains("nebula"),
                "The snippet should contain the searched term."
        );
    }

    @Test
    void shouldReturnCorrectNumberOfResultsForRequestedPage() {

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/one",
                        "Java One",
                        "Java programming language."
                ),
                new Document(
                        2,
                        "https://example.test/two",
                        "Java Two",
                        "Java development tools."
                ),
                new Document(
                        3,
                        "https://example.test/three",
                        "Java Three",
                        "Java software engineering."
                )
        );

        SearchResponse firstPage =
                fixture.searchService.search("java", 1, 2);

        SearchResponse secondPage =
                fixture.searchService.search("java", 2, 2);

        assertEquals(3, firstPage.getTotalResults());
        assertEquals(2, firstPage.getResults().size());
        assertEquals(1, secondPage.getResults().size());
    }

    @Test
    void shouldRejectInvalidPaginationValues() {

        SearchFixture fixture = createFixture(
                new Document(
                        1,
                        "https://example.test/one",
                        "Java Guide",
                        "Java programming language."
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> fixture.searchService.search("java", 0, 10)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> fixture.searchService.search("java", 1, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> fixture.searchService.search("java", 1, 101)
        );
    }

    private SearchFixture createFixture(Document... documents) {

        DocumentRepository repository = new DocumentRepository();

        InvertedIndex invertedIndex = new InvertedIndex();

        IndexingService indexingService =
                new IndexingService(invertedIndex);

        DocumentProcessor documentProcessor =
                new DocumentProcessor();

        List<ProcessedDocument> processedDocuments =
                new ArrayList<>();

        for (Document document : documents) {

            repository.addDocument(document);

            ProcessedDocument processed =
                    documentProcessor.process(document);

            processedDocuments.add(processed);

            indexingService.indexDocument(processed);
        }

        KeywordSearchService searchService =
                new KeywordSearchService(
                        indexingService.getInvertedIndex(),
                        repository,
                        processedDocuments
                );

        return new SearchFixture(searchService);
    }

    private static class SearchFixture {

        private final KeywordSearchService searchService;

        private SearchFixture(KeywordSearchService searchService) {
            this.searchService = searchService;
        }
    }
}
