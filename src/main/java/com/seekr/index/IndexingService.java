
package com.seekr.index;

import com.seekr.parser.ProcessedDocument;

import java.util.Map;

public class IndexingService {

    private final InvertedIndex invertedIndex;

    public IndexingService(InvertedIndex invertedIndex) {
        this.invertedIndex = invertedIndex;
    }

    public void indexDocument(ProcessedDocument document) {

        int documentId = document.getDocumentId();

        Map<String, Integer> frequencies =
                document.getTermFrequencies();

        for (Map.Entry<String, Integer> entry
                : frequencies.entrySet()) {

            String term = entry.getKey();
            int frequency = entry.getValue();

            invertedIndex.addTerm(
                    term,
                    documentId,
                    frequency
            );
        }
    }

    public void updateDocument(ProcessedDocument document) {

        // Remove every old posting belonging to this document.
        invertedIndex.removeDocument(
                document.getDocumentId()
        );

        // Add postings generated from its latest content.
        indexDocument(document);
    }

    public void removeDocument(int documentId) {

        invertedIndex.removeDocument(documentId);
    }

    public InvertedIndex getInvertedIndex() {
        return invertedIndex;
    }
}
