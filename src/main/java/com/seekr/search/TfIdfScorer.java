
package com.seekr.search;

import com.seekr.index.InvertedIndex;

public class TfIdfScorer {

    private final InvertedIndex invertedIndex;
    private final int totalDocuments;

    public TfIdfScorer(
            InvertedIndex invertedIndex,
            int totalDocuments
    ) {

        if (totalDocuments < 0) {
            throw new IllegalArgumentException(
                    "Total documents cannot be negative."
            );
        }

        this.invertedIndex = invertedIndex;
        this.totalDocuments = totalDocuments;
    }

    public double calculateTf(int termFrequency) {

        if (termFrequency <= 0) {
            return 0.0;
        }

        return 1.0 + Math.log(termFrequency);
    }

    public double calculateIdf(String term) {

        if (totalDocuments == 0) {
            return 0.0;
        }

        int documentFrequency = invertedIndex
                .search(term)
                .size();

        return Math.log(
                (totalDocuments + 1.0)
                        / (documentFrequency + 1.0)
        ) + 1.0;
    }

    public double calculateScore(
            String term,
            int termFrequency
    ) {

        double tf = calculateTf(termFrequency);
        double idf = calculateIdf(term);

        return tf * idf;
    }
}
