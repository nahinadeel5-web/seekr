
package com.seekr.index;

public class Posting {

    private final int documentId;
    private final int termFrequency;

    public Posting(int documentId, int termFrequency) {
        this.documentId = documentId;
        this.termFrequency = termFrequency;
    }

    public int getDocumentId() {
        return documentId;
    }

    public int getTermFrequency() {
        return termFrequency;
    }

    @Override
    public String toString() {
        return "Posting{" +
                "documentId=" + documentId +
                ", termFrequency=" + termFrequency +
                '}';
    }
}
