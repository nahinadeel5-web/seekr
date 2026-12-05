
package com.seekr.search;

import com.seekr.index.InvertedIndex;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TfIdfScorerTest {

    @Test
    void shouldCalculateTermFrequency() {

        TfIdfScorer scorer = new TfIdfScorer(
                new InvertedIndex(),
                3
        );

        assertEquals(1.0, scorer.calculateTf(1), 0.000001);
        assertEquals(1.0 + Math.log(2),
                scorer.calculateTf(2), 0.000001);
        assertEquals(1.0 + Math.log(5),
                scorer.calculateTf(5), 0.000001);
    }

    @Test
    void shouldReturnZeroForNonPositiveTermFrequency() {

        TfIdfScorer scorer = new TfIdfScorer(
                new InvertedIndex(),
                3
        );

        assertEquals(0.0, scorer.calculateTf(0));
        assertEquals(0.0, scorer.calculateTf(-1));
    }

    @Test
    void shouldCalculateIdfUsingSmoothedFormula() {

        InvertedIndex index = new InvertedIndex();

        index.addTerm("java", 1, 2);
        index.addTerm("java", 2, 1);

        TfIdfScorer scorer = new TfIdfScorer(index, 3);

        double expected = Math.log(4.0 / 3.0) + 1.0;

        assertEquals(
                expected,
                scorer.calculateIdf("java"),
                0.000001
        );
    }

    @Test
    void shouldCalculateIdfForUnknownTerm() {

        TfIdfScorer scorer = new TfIdfScorer(
                new InvertedIndex(),
                3
        );

        double expected = Math.log(4.0) + 1.0;

        assertEquals(
                expected,
                scorer.calculateIdf("unknown"),
                0.000001
        );
    }

    @Test
    void shouldReturnZeroIdfWhenThereAreNoDocuments() {

        TfIdfScorer scorer = new TfIdfScorer(
                new InvertedIndex(),
                0
        );

        assertEquals(0.0, scorer.calculateIdf("java"));
    }

    @Test
    void shouldCalculateCompleteTfIdfScore() {

        InvertedIndex index = new InvertedIndex();

        index.addTerm("java", 1, 2);
        index.addTerm("java", 2, 1);

        TfIdfScorer scorer = new TfIdfScorer(index, 3);

        double expected =
                (1.0 + Math.log(2))
                * (Math.log(4.0 / 3.0) + 1.0);

        assertEquals(
                expected,
                scorer.calculateScore("java", 2),
                0.000001
        );
    }

    @Test
    void shouldReturnZeroScoreForNonPositiveTermFrequency() {

        TfIdfScorer scorer = new TfIdfScorer(
                new InvertedIndex(),
                3
        );

        assertEquals(0.0, scorer.calculateScore("java", 0));
        assertEquals(0.0, scorer.calculateScore("java", -2));
    }

    @Test
    void shouldRejectNegativeDocumentCount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new TfIdfScorer(
                        new InvertedIndex(),
                        -1
                )
        );
    }
}
