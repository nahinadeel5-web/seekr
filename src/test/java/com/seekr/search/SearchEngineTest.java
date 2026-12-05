
package com.seekr.search;

import com.seekr.index.IndexEntry;
import com.seekr.index.InvertedIndex;
import com.seekr.index.Posting;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import com.seekr.parser.ProcessedDocument;
import com.seekr.parser.DocumentProcessor;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SearchEngineTest {

    @Test
    void shouldBuildAndSaveIndex() {

        DocumentRepository documents = new DocumentRepository();

        documents.addDocument(
                new Document(
                        1,
                        "https://example.test/java",
                        "Java Guide",
                        "Java programming language."
                )
        );

        InMemoryIndexRepository indexRepository =
                new InMemoryIndexRepository();

        SearchEngine engine =
                new SearchEngine(documents, indexRepository);

        engine.buildIndex();

        assertTrue(indexRepository.wasSaved());
        assertTrue(
                indexRepository.loadIndex().getUniqueTermCount() > 0
        );

        assertEquals(1, engine.search("java").size());
    }

    @Test
    void shouldLoadPreviouslySavedIndex() {

        DocumentRepository documents = new DocumentRepository();

        documents.addDocument(
                new Document(
                        1,
                        "https://example.test/java",
                        "Java Guide",
                        "Java programming language."
                )
        );

        InMemoryIndexRepository indexRepository =
                new InMemoryIndexRepository();

        SearchEngine firstEngine =
                new SearchEngine(documents, indexRepository);

        firstEngine.buildIndex();

        SearchEngine secondEngine =
                new SearchEngine(documents, indexRepository);

        secondEngine.loadOrBuildIndex();

        assertEquals(1, secondEngine.search("java").size());
        assertTrue(
                secondEngine.getInvertedIndex().getUniqueTermCount() > 0
        );
    }

    @Test
    void shouldRebuildIndexWhenSavedIndexIsEmpty() {

        DocumentRepository documents = new DocumentRepository();

        documents.addDocument(
                new Document(
                        1,
                        "https://example.test/python",
                        "Python Guide",
                        "Python programming language."
                )
        );

        InMemoryIndexRepository indexRepository =
                new InMemoryIndexRepository();

        SearchEngine engine =
                new SearchEngine(documents, indexRepository);

        engine.loadOrBuildIndex();

        assertTrue(indexRepository.wasSaved());
        assertEquals(1, engine.search("python").size());
    }

    @Test
    void shouldUpdateDocumentAndRemoveOldSearchTerms() {

        DocumentRepository documents = new DocumentRepository();

        documents.addDocument(
                new Document(
                        1,
                        "https://example.test/language",
                        "Java Guide",
                        "Java is a programming language."
                )
        );

        InMemoryIndexRepository indexRepository =
                new InMemoryIndexRepository();

        SearchEngine engine =
                new SearchEngine(documents, indexRepository);

        engine.buildIndex();

        assertEquals(1, engine.search("java").size());

        Document updatedDocument = new Document(
                1,
                "https://example.test/language",
                "Python Guide",
                "Python is a programming language."
        );

        engine.updateDocument(updatedDocument);

        assertTrue(engine.search("java").isEmpty());
        assertEquals(1, engine.search("python").size());

        assertEquals(
                "Python Guide",
                documents.findById(1).orElseThrow().getTitle()
        );

        assertEquals(1, engine.getProcessedDocuments().size());
    }

    @Test
    void shouldPreserveOtherDocumentsWhenOneDocumentIsUpdated() {

        DocumentRepository documents = new DocumentRepository();

        documents.addDocument(
                new Document(
                        1,
                        "https://example.test/first",
                        "Java Guide",
                        "Java programming language."
                )
        );

        documents.addDocument(
                new Document(
                        2,
                        "https://example.test/second",
                        "Python Guide",
                        "Python programming language."
                )
        );

        InMemoryIndexRepository indexRepository =
                new InMemoryIndexRepository();

        SearchEngine engine =
                new SearchEngine(documents, indexRepository);

        engine.buildIndex();

        engine.updateDocument(
                new Document(
                        1,
                        "https://example.test/first",
                        "Kotlin Guide",
                        "Kotlin programming language."
                )
        );

        assertEquals(1, engine.search("kotlin").size());
        assertEquals(1, engine.search("python").size());
        assertTrue(engine.search("java").isEmpty());
    }

    @Test
    void shouldRejectNullDocumentUpdates() {

        SearchEngine engine = new SearchEngine(
                new DocumentRepository(),
                new InMemoryIndexRepository()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.updateDocument(null)
        );
    }

    @Test
    void shouldRejectDocumentsWithoutValidDatabaseIds() {

        SearchEngine engine = new SearchEngine(
                new DocumentRepository(),
                new InMemoryIndexRepository()
        );

        Document invalidDocument = new Document(
                0,
                "https://example.test/invalid",
                "Invalid",
                "This document has no database ID."
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.updateDocument(invalidDocument)
        );
    }

    @Test
    void shouldRejectNullRepositories() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new SearchEngine(
                        null,
                        new InMemoryIndexRepository()
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new SearchEngine(
                        new DocumentRepository(),
                        null
                )
        );
    }

    private static class InMemoryIndexRepository
            implements SearchEngine.IndexRepository {

        private InvertedIndex savedIndex = new InvertedIndex();

        private boolean saved;

        @Override
        public InvertedIndex loadIndex() {
            return savedIndex;
        }

        @Override
        public void saveIndex(InvertedIndex invertedIndex) {
            savedIndex = invertedIndex;
            saved = true;
        }

        @Override
        public void replaceDocumentIndex(
                ProcessedDocument document
        ) {

            InvertedIndex updatedIndex = new InvertedIndex();

            for (Map.Entry<String, IndexEntry> entry
                    : savedIndex.getAllEntries().entrySet()) {

                String term = entry.getKey();

                for (Posting posting : entry.getValue().getPostings()) {

                    if (posting.getDocumentId()
                            != document.getDocumentId()) {

                        updatedIndex.addTerm(
                                term,
                                posting.getDocumentId(),
                                posting.getTermFrequency()
                        );
                    }
                }
            }

            for (Map.Entry<String, Integer> entry
                    : document.getTermFrequencies().entrySet()) {

                updatedIndex.addTerm(
                        entry.getKey(),
                        document.getDocumentId(),
                        entry.getValue()
                );
            }

            savedIndex = updatedIndex;
        }

        private boolean wasSaved() {
            return saved;
        }
    }
}
