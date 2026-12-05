
package com.seekr.search;

import com.seekr.index.InvertedIndex;
import com.seekr.parser.ProcessedDocument;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BM25ScorerTest {

    private ProcessedDocument createDocument(
            int id,
            List<String> tokens
    ) {

        return new ProcessedDocument(
                id,
                "https://example.com/" + id,
                "Document " + id,
                String.join(" ", tokens),
                tokens,
                Map.of(),
                Map.of()
        );
    }

    @Test
    void shouldCalculateAverageDocumentLength() {

        List<ProcessedDocument> documents = List.of(
                createDocument(1, List.of("java", "search", "engine")),
                createDocument(2, List.of("python", "programming"))
        );

        BM25Scorer scorer = new BM25Scorer(
                new InvertedIndex(),
                documents
        );

        assertEquals(2.5, scorer.getAverageDocumentLength(), 0.000001);
        assertEquals(2, scorer.getTotalDocuments());
    }

    @Test
    void shouldReturnZeroAverageLengthForEmptyCollection() {

        BM25Scorer scorer = new BM25Scorer(
                new InvertedIndex(),
                List.of()
        );

        assertEquals(0.0, scorer.getAverageDocumentLength());
        assertEquals(0, scorer.getTotalDocuments());
    }

    @Test
    void shouldCalculateBm25Idf() {

        InvertedIndex index = new InvertedIndex();

        index.addTerm("java", 1, 2);

        List<ProcessedDocument> documents = List.of(
                createDocument(1, List.of("java", "search")),
                createDocument(2, List.of("python", "code")),
                createDocument(3, List.of("web", "development"))
        );

        BM25Scorer scorer = new BM25Scorer(index, documents);

        double expected = Math.log(
                1.0 + (3.0 - 1.0 + 0.5) / (1.0 + 0.5)
        );

        assertEquals(
                expected,
                scorer.calculateIdf("java"),
                0.000001
        );
    }

    @Test
    void shouldReturnZeroIdfWhenThereAreNoDocuments() {

        BM25Scorer scorer = new BM25Scorer(
                new InvertedIndex(),
                List.of()
        );

        assertEquals(0.0, scorer.calculateIdf("java"));
    }

    @Test
    void shouldReturnZeroScoreForNonPositiveTermFrequency() {

        List<ProcessedDocument> documents = List.of(
                createDocument(1, List.of("java", "search"))
        );

        BM25Scorer scorer = new BM25Scorer(
                new InvertedIndex(),
                documents
        );

        assertEquals(
                0.0,
                scorer.calculateScore("java", 0, 1)
        );

        assertEquals(
                0.0,
                scorer.calculateScore("java", -1, 1)
        );
    }

    @Test
    void shouldReturnZeroScoreWhenAverageLengthIsZero() {

        ProcessedDocument emptyDocument = createDocument(
                1,
                List.of()
        );

        InvertedIndex index = new InvertedIndex();
        index.addTerm("java", 1, 1);

        BM25Scorer scorer = new BM25Scorer(
                index,
                List.of(emptyDocument)
        );

        assertEquals(
                0.0,
                scorer.calculateScore("java", 1, 1)
        );
    }

    @Test
    void shouldCalculateCompleteBm25Score() {

        InvertedIndex index = new InvertedIndex();
        index.addTerm("java", 1, 2);

        List<ProcessedDocument> documents = List.of(
                createDocument(1, List.of("java", "search", "engine")),
                createDocument(2, List.of("python", "programming"))
        );

        BM25Scorer scorer = new BM25Scorer(index, documents);

        double idf = Math.log(
                1.0 + (2.0 - 1.0 + 0.5) / (1.0 + 0.5)
        );

        double documentLength = 3.0;
        double averageLength = 2.5;
        double termFrequency = 2.0;

        double normalization =
                1.0 - 0.75
                + 0.75 * documentLength / averageLength;

        double expected = idf
                * (termFrequency * (1.5 + 1.0))
                / (termFrequency + 1.5 * normalization);

        assertEquals(
                expected,
                scorer.calculateScore("java", 2, 1),
                0.000001
        );
    }

    @Test
    void shouldGiveHigherScoreToShorterDocumentWhenOtherFactorsMatch() {

        InvertedIndex index = new InvertedIndex();

        index.addTerm("java", 1, 2);
        index.addTerm("java", 2, 2);

        List<ProcessedDocument> documents = List.of(
                createDocument(1, List.of("java", "code")),
                createDocument(2, List.of(
                        "java", "code", "search",
                        "engine", "programming", "development"
                ))
        );

        BM25Scorer scorer = new BM25Scorer(index, documents);

        double shorterDocumentScore =
                scorer.calculateScore("java", 2, 1);

        double longerDocumentScore =
                scorer.calculateScore("java", 2, 2);

        assertTrue(shorterDocumentScore > longerDocumentScore);
    }
}
