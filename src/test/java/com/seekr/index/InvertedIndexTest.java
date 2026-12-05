
package com.seekr.index;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InvertedIndexTest {

    private InvertedIndex invertedIndex;

    @BeforeEach
    void setUp() {
        invertedIndex = new InvertedIndex();
    }

    @Test
    void shouldAddTermToIndex() {

        invertedIndex.addTerm("java", 1, 3);

        assertTrue(invertedIndex.containsTerm("java"));
        assertEquals(1, invertedIndex.getUniqueTermCount());
    }

    @Test
    void shouldStoreMultipleDocumentsForSameTerm() {

        invertedIndex.addTerm("java", 1, 3);
        invertedIndex.addTerm("java", 2, 5);

        List<Posting> postings = invertedIndex.search("java");

        assertEquals(2, postings.size());
        assertEquals(2, invertedIndex.getEntry("java").getDocumentFrequency());
    }

    @Test
    void shouldStoreCorrectTermFrequency() {

        invertedIndex.addTerm("java", 1, 4);

        Posting posting = invertedIndex.search("java").get(0);

        assertEquals(1, posting.getDocumentId());
        assertEquals(4, posting.getTermFrequency());
    }

    @Test
    void shouldReturnEmptyListForUnknownTerm() {

        List<Posting> results = invertedIndex.search("python");

        assertTrue(results.isEmpty());
    }

    @Test
    void shouldRemoveDocumentFromIndex() {

        invertedIndex.addTerm("java", 1, 3);
        invertedIndex.addTerm("java", 2, 2);

        invertedIndex.removeDocument(1);

        List<Posting> postings = invertedIndex.search("java");

        assertEquals(1, postings.size());
        assertEquals(2, postings.get(0).getDocumentId());
    }

    @Test
    void shouldRemoveTermsWithNoRemainingDocuments() {

        invertedIndex.addTerm("java", 1, 3);
        invertedIndex.addTerm("python", 2, 2);

        invertedIndex.removeDocument(1);

        assertFalse(invertedIndex.containsTerm("java"));
        assertTrue(invertedIndex.containsTerm("python"));
        assertEquals(1, invertedIndex.getUniqueTermCount());
    }

    @Test
    void shouldReturnNullForUnknownIndexEntry() {

        assertNull(invertedIndex.getEntry("unknown"));
    }

    @Test
    void shouldReturnCorrectUniqueTermCount() {

        invertedIndex.addTerm("java", 1, 2);
        invertedIndex.addTerm("python", 1, 1);
        invertedIndex.addTerm("backend", 2, 3);

        assertEquals(3, invertedIndex.getUniqueTermCount());
    }
}
