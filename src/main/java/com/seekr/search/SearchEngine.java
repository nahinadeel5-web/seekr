
package com.seekr.search;

import com.seekr.database.PostgresIndexRepository;
import com.seekr.index.IndexingService;
import com.seekr.index.InvertedIndex;
import com.seekr.index.IndexEntry;
import com.seekr.index.Posting;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import com.seekr.parser.DocumentProcessor;
import com.seekr.parser.ProcessedDocument;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SearchEngine {

    public interface IndexRepository {

        InvertedIndex loadIndex() throws SQLException;

        void saveIndex(InvertedIndex invertedIndex)
                throws SQLException;

        void replaceDocumentIndex(ProcessedDocument document)
                throws SQLException;
    }

    private final DocumentRepository repository;
    private final DocumentProcessor documentProcessor;
    private final IndexRepository databaseIndexRepository;

    private IndexingService indexingService;
    private final List<ProcessedDocument> processedDocuments;

    private KeywordSearchService keywordSearchService;

    public SearchEngine(DocumentRepository repository) {

        this(
                repository,
                new PostgresIndexRepositoryAdapter(
                        new PostgresIndexRepository()
                )
        );
    }

    public SearchEngine(
            DocumentRepository repository,
            IndexRepository databaseIndexRepository
    ) {

        if (repository == null) {
            throw new IllegalArgumentException(
                    "Document repository cannot be null."
            );
        }

        if (databaseIndexRepository == null) {
            throw new IllegalArgumentException(
                    "Index repository cannot be null."
            );
        }

        this.repository = repository;
        this.databaseIndexRepository = databaseIndexRepository;
        this.documentProcessor = new DocumentProcessor();

        this.indexingService = new IndexingService(
                new InvertedIndex()
        );

        this.processedDocuments = new ArrayList<>();
    }

    public synchronized void loadOrBuildIndex() {

        processedDocuments.clear();

        try {

            InvertedIndex savedIndex =
                    databaseIndexRepository.loadIndex();

            List<Document> documents = repository.findAll();

            Set<Integer> expectedDocumentIds = new HashSet<>();

            for (Document document : documents) {

                ProcessedDocument processed =
                        documentProcessor.process(document);

                processedDocuments.add(processed);

                if (!processed.getTermFrequencies().isEmpty()) {
                    expectedDocumentIds.add(document.getId());
                }
            }

            Set<Integer> indexedDocumentIds = new HashSet<>();

            for (IndexEntry entry : savedIndex.getAllEntries().values()) {

                for (Posting posting : entry.getPostings()) {

                    indexedDocumentIds.add(
                            posting.getDocumentId()
                    );
                }
            }

            boolean indexIsValid =
                    savedIndex.getUniqueTermCount() > 0
                            && indexedDocumentIds.equals(expectedDocumentIds);

            if (!documents.isEmpty() && !indexIsValid) {

                System.out.println(
                        "Persisted index is missing or incomplete."
                );

                System.out.println(
                        "Building a fresh index..."
                );

                buildIndex();

                return;
            }

            indexingService = new IndexingService(savedIndex);

            refreshSearchService();

            System.out.println("Persisted search index loaded!");

            System.out.println(
                    "Processed documents: " + processedDocuments.size()
            );

            System.out.println(
                    "Unique searchable terms: "
                            + savedIndex.getUniqueTermCount()
            );

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Could not load the persisted search index.",
                    exception
            );
        }
    }

    public synchronized void loadPersistedIndex() {
        loadOrBuildIndex();
    }

    public synchronized void buildIndex() {

        processedDocuments.clear();

        InvertedIndex freshIndex = new InvertedIndex();

        IndexingService freshIndexingService =
                new IndexingService(freshIndex);

        List<Document> documents = repository.findAll();

        for (Document document : documents) {

            ProcessedDocument processed =
                    documentProcessor.process(document);

            freshIndexingService.indexDocument(processed);

            processedDocuments.add(processed);
        }

        try {

            databaseIndexRepository.saveIndex(freshIndex);

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Could not save the rebuilt index to PostgreSQL.",
                    exception
            );
        }

        indexingService = freshIndexingService;

        refreshSearchService();

        System.out.println("Indexing completed!");

        System.out.println(
                "Processed documents: " + processedDocuments.size()
        );

        System.out.println(
                "Unique searchable terms: "
                        + getInvertedIndex().getUniqueTermCount()
        );

        System.out.println(
                "Persistent index saved to PostgreSQL."
        );
    }

    public synchronized void updateDocument(Document document) {

        if (document == null) {
            throw new IllegalArgumentException(
                    "Document cannot be null."
            );
        }

        if (document.getId() <= 0) {
            throw new IllegalArgumentException(
                    "Document must have a valid database ID."
            );
        }

        ProcessedDocument processed =
                documentProcessor.process(document);

        try {

            databaseIndexRepository.replaceDocumentIndex(
                    processed
            );

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Could not update the document's persistent index.",
                    exception
            );
        }

        repository.addDocument(document);

        indexingService.updateDocument(processed);

        processedDocuments.removeIf(
                existing -> existing.getDocumentId()
                        == document.getId()
        );

        processedDocuments.add(processed);

        refreshSearchService();

        System.out.println(
                "Document indexed incrementally: " + document.getUrl()
        );
    }

    private void refreshSearchService() {

        keywordSearchService = new KeywordSearchService(
                getInvertedIndex(),
                repository,
                processedDocuments
        );
    }

    public synchronized List<SearchResult> search(String query) {

        ensureIndexBuilt();

        return keywordSearchService.search(query);
    }

    public synchronized SearchResponse search(
            String query,
            int page,
            int pageSize
    ) {

        ensureIndexBuilt();

        return keywordSearchService.search(
                query,
                page,
                pageSize
        );
    }

    public synchronized void setRankingStrategy(
            RankingStrategy strategy
    ) {

        ensureIndexBuilt();

        keywordSearchService.setRankingStrategy(strategy);
    }

    public synchronized RankingStrategy getRankingStrategy() {

        ensureIndexBuilt();

        return keywordSearchService.getRankingStrategy();
    }

    private void ensureIndexBuilt() {

        if (keywordSearchService == null) {
            throw new IllegalStateException(
                    "Load or build the index before searching."
            );
        }
    }

    public synchronized InvertedIndex getInvertedIndex() {
        return indexingService.getInvertedIndex();
    }

    public synchronized List<ProcessedDocument> getProcessedDocuments() {
        return List.copyOf(processedDocuments);
    }

    private static class PostgresIndexRepositoryAdapter
            implements IndexRepository {

        private final PostgresIndexRepository repository;

        private PostgresIndexRepositoryAdapter(
                PostgresIndexRepository repository
        ) {
            this.repository = repository;
        }

        @Override
        public InvertedIndex loadIndex() throws SQLException {
            return repository.loadIndex();
        }

        @Override
        public void saveIndex(InvertedIndex invertedIndex)
                throws SQLException {
            repository.saveIndex(invertedIndex);
        }

        @Override
        public void replaceDocumentIndex(
                ProcessedDocument document
        ) throws SQLException {
            repository.replaceDocumentIndex(document);
        }
    }
}
