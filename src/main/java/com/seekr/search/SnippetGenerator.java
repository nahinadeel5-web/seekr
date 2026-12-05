
package com.seekr.search;

import com.seekr.parser.TextProcessor;

import java.util.List;
import java.util.Locale;

public class SnippetGenerator {

    private static final int MAX_LENGTH = 180;
    private static final int CONTEXT_BEFORE = 70;

    private final TextProcessor textProcessor;

    public SnippetGenerator() {
        this.textProcessor = new TextProcessor();
    }

    public String generate(String content, String query) {

        if (content == null || content.isBlank()) {
            return "";
        }

        List<String> queryTerms = textProcessor.process(query);

        if (queryTerms.isEmpty()) {
            return shorten(content);
        }

        String lowerContent = content.toLowerCase(Locale.ROOT);

        int firstMatch = -1;

        for (String term : queryTerms) {

            int position = lowerContent.indexOf(
                    term.toLowerCase(Locale.ROOT)
            );

            if (position >= 0
                    && (firstMatch == -1 || position < firstMatch)) {

                firstMatch = position;
            }
        }

        if (firstMatch == -1) {
            return shorten(content);
        }

        int start = Math.max(
                0,
                firstMatch - CONTEXT_BEFORE
        );

        int end = Math.min(
                content.length(),
                start + MAX_LENGTH
        );

        if (start > 0) {

            int nextSpace = content.indexOf(' ', start);

            if (nextSpace >= 0 && nextSpace < firstMatch) {
                start = nextSpace + 1;
            }
        }

        if (end < content.length()) {

            int previousSpace = content.lastIndexOf(' ', end);

            if (previousSpace > start) {
                end = previousSpace;
            }
        }

        String snippet = content.substring(start, end).trim();

        if (start > 0) {
            snippet = "..." + snippet;
        }

        if (end < content.length()) {
            snippet = snippet + "...";
        }

        return snippet;
    }

    private String shorten(String content) {

        if (content.length() <= MAX_LENGTH) {
            return content;
        }

        return content.substring(0, MAX_LENGTH).trim() + "...";
    }
}
