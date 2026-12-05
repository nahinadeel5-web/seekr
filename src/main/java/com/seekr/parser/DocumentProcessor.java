
package com.seekr.parser;

import com.seekr.model.Document;

import java.util.List;
import java.util.Map;

public class DocumentProcessor {

    private final TextProcessor textProcessor;

    public DocumentProcessor() {
        this.textProcessor = new TextProcessor();
    }

    public ProcessedDocument process(Document document) {

        String title = document.getTitle();

        String originalText = title
                + " "
                + document.getContent();

        String normalizedText = textProcessor.normalize(originalText);

        List<String> tokens = textProcessor.process(originalText);

        Map<String, Integer> frequencies =
                textProcessor.calculateTermFrequency(originalText);

        Map<String, Integer> titleFrequencies =
                textProcessor.calculateTermFrequency(title);

        return new ProcessedDocument(
                document.getId(),
                document.getUrl(),
                title,
                normalizedText,
                tokens,
                frequencies,
                titleFrequencies
        );
    }
}
