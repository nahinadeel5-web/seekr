
package com.seekr.parser;

import java.util.Set;

public class StopWords {

    private static final Set<String> WORDS = Set.of(
            "a", "an", "the",
            "and", "or", "but",
            "is", "am", "are", "was", "were",
            "be", "been", "being",
            "to", "of", "in", "on", "at",
            "for", "from", "by", "with",
            "about", "as", "into", "through",
            "it", "its", "this", "that",
            "these", "those",
            "i", "you", "he", "she", "we", "they",
            "me", "him", "her", "us", "them",
            "my", "your", "his", "our", "their",
            "what", "which", "who", "whom",
            "when", "where", "why", "how",
            "do", "does", "did",
            "has", "have", "had",
            "can", "could", "will", "would",
            "shall", "should", "may", "might",
            "not", "no", "yes",
            "if", "then", "than", "so",
            "there", "here", "also",
            "all", "any", "some",
            "more", "most", "other",
            "such", "only", "very"
    );

    public boolean isStopWord(String word) {
        return WORDS.contains(word);
    }

    public Set<String> getAll() {
        return WORDS;
    }
}
