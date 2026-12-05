
package com.seekr.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextProcessorTest {

    private TextProcessor textProcessor;

    @BeforeEach
    void setUp() {
        textProcessor = new TextProcessor();
    }

    @Test
    void shouldNormalizeTextToLowercase() {

        String result = textProcessor.normalize(
                "JAVA Programming ENGINE"
        );

        assertEquals("java programming engine", result);
    }

    @Test
    void shouldRemovePunctuationAndSpecialCharacters() {

        String result = textProcessor.normalize(
                "Hello, World! Java + Python."
        );

        assertEquals("hello world java python", result);
    }

    @Test
    void shouldRemoveAccentsFromText() {

        String result = textProcessor.normalize(
                "Café résumé"
        );

        assertEquals("cafe resume", result);
    }

    @Test
    void shouldHandleNullAndBlankText() {

        assertEquals("", textProcessor.normalize(null));
        assertEquals("", textProcessor.normalize(""));
        assertEquals("", textProcessor.normalize("   "));
    }

    @Test
    void shouldTokenizeTextIntoWords() {

        List<String> result = textProcessor.tokenize(
                "Java is a powerful language"
        );

        assertEquals(
                List.of("java", "is", "a", "powerful", "language"),
                result
        );
    }

    @Test
    void shouldReturnEmptyListForEmptyText() {

        assertEquals(List.of(), textProcessor.tokenize(""));
        assertEquals(List.of(), textProcessor.tokenize(null));
    }

    @Test
    void shouldRemoveStopWords() {

        List<String> result = textProcessor.removeStopWords(
                List.of("the", "java", "is", "powerful", "and", "fast")
        );

        assertEquals(
                List.of("java", "powerful", "fast"),
                result
        );
    }

    @Test
    void shouldProcessTextByRemovingStopWords() {

        List<String> result = textProcessor.process(
                "The Java engine is fast and reliable!"
        );

        assertEquals(
                List.of("java", "engine", "fast", "reliable"),
                result
        );
    }

    @Test
    void shouldCalculateTermFrequencies() {

        Map<String, Integer> result =
                textProcessor.calculateTermFrequency(
                        "Java java programming and Java"
                );

        assertEquals(
                Map.of(
                        "java", 3,
                        "programming", 1
                ),
                result
        );
    }

    @Test
    void shouldReturnEmptyFrequenciesForEmptyText() {

        Map<String, Integer> result =
                textProcessor.calculateTermFrequency("");

        assertEquals(Map.of(), result);
    }
}
