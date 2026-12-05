
package com.seekr.parser;

import com.seekr.index.TermFrequency;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TextProcessor {

    private final StopWords stopWords;
    private final TermFrequency termFrequency;

    public TextProcessor() {
        this.stopWords = new StopWords();
        this.termFrequency = new TermFrequency();
    }

    public String normalize(String text) {

        if (text == null || text.isBlank()) {
            return "";
        }

        String normalized = Normalizer.normalize(
                text,
                Normalizer.Form.NFD
        );

        normalized = normalized.replaceAll("\\p{M}", "");

        normalized = normalized.toLowerCase(Locale.ROOT);

        normalized = normalized.replaceAll("[^a-z0-9\\s]", " ");

        normalized = normalized.replaceAll("\\s+", " ");

        return normalized.trim();
    }

    public List<String> tokenize(String text) {

        String normalizedText = normalize(text);

        if (normalizedText.isEmpty()) {
            return List.of();
        }

        String[] words = normalizedText.split("\\s+");

        List<String> tokens = new ArrayList<>();

        for (String word : words) {

            if (!word.isBlank()) {
                tokens.add(word);
            }
        }

        return tokens;
    }

    public List<String> removeStopWords(List<String> tokens) {

        List<String> filteredTokens = new ArrayList<>();

        for (String token : tokens) {

            if (!stopWords.isStopWord(token)) {
                filteredTokens.add(token);
            }
        }

        return filteredTokens;
    }

    public List<String> process(String text) {

        List<String> tokens = tokenize(text);

        return removeStopWords(tokens);
    }

    public Map<String, Integer> calculateTermFrequency(String text) {

        List<String> processedTokens = process(text);

        return termFrequency.calculate(processedTokens);
    }
}
