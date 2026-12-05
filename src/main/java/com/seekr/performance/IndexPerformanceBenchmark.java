
package com.seekr.performance;

import com.seekr.index.IndexEntry;
import com.seekr.index.IndexingService;
import com.seekr.index.InvertedIndex;
import com.seekr.index.Posting;
import com.seekr.parser.ProcessedDocument;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class IndexPerformanceBenchmark {

    private static final int[] CORPUS_SIZES = {
            1_000, 5_000, 10_000
    };

    private static final int VOCABULARY_SIZE = 2_000;
    private static final int TERMS_PER_DOCUMENT = 40;

    private static final int WARMUP_ITERATIONS = 20_000;
    private static final int MEASURED_ITERATIONS = 50_000;
    private static final int TRIALS = 5;

    private static volatile long blackhole;

    public static void main(String[] args) {

        System.out.println("======================================");
        System.out.println(" SEEKR INDEX PERFORMANCE BENCHMARK");
        System.out.println("======================================");

        System.out.println("Measured trials: " + TRIALS);
        System.out.println("Lookup iterations per trial: "
                + MEASURED_ITERATIONS);

        for (int corpusSize : CORPUS_SIZES) {
            runBenchmark(corpusSize);
        }

        System.out.println("\nBenchmark completed.");
    }

    private static void runBenchmark(int documentCount) {

        System.out.println("\n--------------------------------------");
        System.out.println("Documents: " + documentCount);
        System.out.println("--------------------------------------");

        List<ProcessedDocument> documents =
                generateDocuments(documentCount);

        double indexingMillis =
                benchmarkIndexing(documents);

        // Build a fresh index for lookup and removal measurements.
        InvertedIndex index = buildIndex(documents);

        System.out.printf(
                "Median indexing time: %.3f ms%n",
                indexingMillis
        );

        System.out.println(
                "Unique terms: " + index.getUniqueTermCount()
        );

        System.out.println(
                "Total postings: " + countPostings(index)
        );

        benchmarkLookup(index);
        benchmarkRemoval(documents);
    }

    private static double benchmarkIndexing(
            List<ProcessedDocument> documents
    ) {

        // JVM warm-up.
        buildIndex(documents);

        double[] measurements = new double[TRIALS];

        for (int trial = 0; trial < TRIALS; trial++) {

            InvertedIndex index = new InvertedIndex();
            IndexingService service = new IndexingService(index);

            long start = System.nanoTime();

            for (ProcessedDocument document : documents) {
                service.indexDocument(document);
            }

            long end = System.nanoTime();

            measurements[trial] =
                    (end - start) / 1_000_000.0;

            blackhole += index.getUniqueTermCount();
        }

        return median(measurements);
    }

    private static InvertedIndex buildIndex(
            List<ProcessedDocument> documents
    ) {

        InvertedIndex index = new InvertedIndex();
        IndexingService service = new IndexingService(index);

        for (ProcessedDocument document : documents) {
            service.indexDocument(document);
        }

        return index;
    }

    private static void benchmarkLookup(InvertedIndex index) {

        String commonTerm = "search";
        String rareTerm = "specialized";

        // Warm up both lookup paths.
        runLookups(index, commonTerm, WARMUP_ITERATIONS);
        runLookups(index, rareTerm, WARMUP_ITERATIONS);

        double[] commonMeasurements = new double[TRIALS];
        double[] rareMeasurements = new double[TRIALS];

        for (int trial = 0; trial < TRIALS; trial++) {

            commonMeasurements[trial] =
                    runLookups(
                            index,
                            commonTerm,
                            MEASURED_ITERATIONS
                    );

            rareMeasurements[trial] =
                    runLookups(
                            index,
                            rareTerm,
                            MEASURED_ITERATIONS
                    );
        }

        System.out.printf(
                "Median common-term lookup: %.3f microseconds%n",
                median(commonMeasurements)
        );

        System.out.printf(
                "Median rare-term lookup: %.3f microseconds%n",
                median(rareMeasurements)
        );

        System.out.println("Lookup checksum: " + blackhole);
    }

    private static double runLookups(
            InvertedIndex index,
            String term,
            int iterations
    ) {

        long checksum = 0;

        long start = System.nanoTime();

        for (int i = 0; i < iterations; i++) {

            List<Posting> results = index.search(term);

            checksum += results.size();
        }

        long end = System.nanoTime();

        blackhole += checksum;

        return ((end - start) / 1_000.0) / iterations;
    }

    private static void benchmarkRemoval(
            List<ProcessedDocument> documents
    ) {

        int documentId = documents.get(
                documents.size() / 2
        ).getDocumentId();

        // Warm-up removal on a separate index.
        InvertedIndex warmupIndex = buildIndex(documents);
        new IndexingService(warmupIndex).removeDocument(documentId);

        double[] measurements = new double[TRIALS];

        for (int trial = 0; trial < TRIALS; trial++) {

            // Build outside the timed section.
            InvertedIndex index = buildIndex(documents);
            IndexingService service = new IndexingService(index);

            long start = System.nanoTime();

            service.removeDocument(documentId);

            long end = System.nanoTime();

            measurements[trial] =
                    (end - start) / 1_000_000.0;

            blackhole += index.getUniqueTermCount();
        }

        System.out.printf(
                "Median single-document removal: %.3f ms%n",
                median(measurements)
        );
    }

    private static long countPostings(InvertedIndex index) {

        long total = 0;

        for (Map.Entry<String, IndexEntry> entry
                : index.getAllEntries().entrySet()) {

            total += entry.getValue().getPostings().size();
        }

        return total;
    }

    private static double median(double[] values) {

        double[] sorted = values.clone();

        java.util.Arrays.sort(sorted);

        int middle = sorted.length / 2;

        if (sorted.length % 2 == 0) {
            return (sorted[middle - 1] + sorted[middle]) / 2.0;
        }

        return sorted[middle];
    }

    private static List<ProcessedDocument> generateDocuments(
            int documentCount
    ) {

        List<ProcessedDocument> documents =
                new ArrayList<>();

        for (int i = 1; i <= documentCount; i++) {

            List<String> tokens = new ArrayList<>();

            Map<String, Integer> frequencies =
                    new HashMap<>();

            Map<String, Integer> titleFrequencies =
                    new HashMap<>();

            String title = "Search technology document " + i;

            addTerm(titleFrequencies, "search");
            addTerm(titleFrequencies, "technology");

            for (int j = 0; j < TERMS_PER_DOCUMENT; j++) {

                int vocabularyIndex =
                        (i * 7 + j * 13) % VOCABULARY_SIZE;

                String term = "term" + vocabularyIndex;

                tokens.add(term);
                addTerm(frequencies, term);
            }

            tokens.add("search");
            tokens.add("engine");
            tokens.add("technology");

            addTerm(frequencies, "search");
            addTerm(frequencies, "engine");
            addTerm(frequencies, "technology");

            if (i % 100 == 0) {

                tokens.add("specialized");
                addTerm(frequencies, "specialized");
            }

            String normalizedText = String.join(" ", tokens);

            documents.add(
                    new ProcessedDocument(
                            i,
                            "https://benchmark.seekr/document/" + i,
                            title,
                            normalizedText,
                            tokens,
                            frequencies,
                            titleFrequencies
                    )
            );
        }

        return documents;
    }

    private static void addTerm(
            Map<String, Integer> frequencies,
            String term
    ) {

        frequencies.merge(term, 1, Integer::sum);
    }
}
