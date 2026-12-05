
package com.seekr.parser;

import java.util.List;
import java.util.Map;

public class ProcessedDocument {

    private final int documentId;
    private final String url;
    private final String title;
    private final String normalizedText;
    private final List<String> tokens;
    private final Map<String, Integer> termFrequencies;
    private final Map<String, Integer> titleTermFrequencies;

    public ProcessedDocument(
            int documentId,
            String url,
            String title,
            String normalizedText,
            List<String> tokens,
            Map<String, Integer> termFrequencies,
            Map<String, Integer> titleTermFrequencies
    ) {

        this.documentId = documentId;
        this.url = url;
        this.title = title;
        this.normalizedText = normalizedText;
        this.tokens = List.copyOf(tokens);
        this.termFrequencies = Map.copyOf(termFrequencies);
        this.titleTermFrequencies = Map.copyOf(titleTermFrequencies);
    }

    public int getDocumentId() {
        return documentId;
    }

    public String getUrl() {
        return url;
    }

    public String getTitle() {
        return title;
    }

    public String getNormalizedText() {
        return normalizedText;
    }

    public List<String> getTokens() {
        return tokens;
    }

    public Map<String, Integer> getTermFrequencies() {
        return termFrequencies;
    }

    public Map<String, Integer> getTitleTermFrequencies() {
        return titleTermFrequencies;
    }
}
