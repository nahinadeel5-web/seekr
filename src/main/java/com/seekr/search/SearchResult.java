
package com.seekr.search;

public class SearchResult {

    private final int documentId;
    private final String title;
    private final String url;
    private final double score;
    private final String snippet;

    public SearchResult(
            int documentId,
            String title,
            String url,
            double score,
            String snippet
    ) {
        this.documentId = documentId;
        this.title = title;
        this.url = url;
        this.score = score;
        this.snippet = snippet;
    }

    public int getDocumentId() {
        return documentId;
    }

    public String getTitle() {
        return title;
    }

    public String getUrl() {
        return url;
    }

    public double getScore() {
        return score;
    }

    public String getSnippet() {
        return snippet;
    }
}
