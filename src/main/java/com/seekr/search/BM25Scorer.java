
package com.seekr.search;

import com.seekr.index.InvertedIndex;
import com.seekr.index.Posting;
import com.seekr.parser.ProcessedDocument;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BM25Scorer {

    private static final double K1 = 1.5;
    private static final double B = 0.75;

    private final InvertedIndex invertedIndex;
    private final int totalDocuments;
    private final double averageDocumentLength;
    private final Map<Integer, Integer> documentLengths;

    public BM25Scorer(
            InvertedIndex invertedIndex,
            List<ProcessedDocument> documents
    ) {

        this.invertedIndex = invertedIndex;
        this.totalDocuments = documents.size();

        this.documentLengths = new HashMap<>();

        int totalLength = 0;

        for (ProcessedDocument document : documents) {

            int documentLength = document.getTokens().size();

            documentLengths.put(
                    document.getDocumentId(),
                    documentLength
            );

            totalLength += documentLength;
        }

        this.averageDocumentLength = totalDocuments == 0
                ? 0.0
                : (double) totalLength / totalDocuments;
    }

    public double calculateIdf(String term) {

        if (totalDocuments == 0) {
            return 0.0;
        }

        int documentFrequency = invertedIndex
                .search(term)
                .size();

        return Math.log(
                1.0 +
                (totalDocuments - documentFrequency + 0.5)
                        / (documentFrequency + 0.5)
        );
    }

    public double calculateScore(
            String term,
            int termFrequency,
            int documentId
    ) {

        if (termFrequency <= 0
                || averageDocumentLength == 0.0) {
            return 0.0;
        }

        int documentLength = documentLengths.getOrDefault(
                documentId,
                0
        );

        double idf = calculateIdf(term);

        double lengthNormalization =
                1.0 - B
                + B * documentLength / averageDocumentLength;

        double numerator = termFrequency * (K1 + 1.0);

        double denominator = termFrequency
                + K1 * lengthNormalization;

        return idf * (numerator / denominator);
    }

    public double getAverageDocumentLength() {
        return averageDocumentLength;
    }

    public int getTotalDocuments() {
        return totalDocuments;
    }
}
