
package com.seekr;

import com.seekr.config.SeekrConfig;
import com.seekr.crawler.CrawlerService;
import com.seekr.database.PostgresDocumentRepository;
import com.seekr.model.DemoCorpus;
import com.seekr.model.Document;
import com.seekr.model.DocumentRepository;
import com.seekr.search.EvaluationQuery;
import com.seekr.search.RankingStrategy;
import com.seekr.search.SearchEngine;
import com.seekr.search.SearchEvaluation;
import com.seekr.search.SearchEvaluator;
import com.seekr.search.SearchResult;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class SeekrApplication {

    public void start() {

        System.out.println("================================");
        System.out.println("          SEEKR SEARCH");
        System.out.println("================================");

        DocumentRepository repository = new DocumentRepository();

        PostgresDocumentRepository databaseRepository =
                new PostgresDocumentRepository();

        try {

            for (Document document : databaseRepository.findAll()) {
                repository.addDocument(document);
            }

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not load existing documents.",
                    exception
            );
        }

        System.out.println(
                "Existing documents loaded: " + repository.count()
        );

        System.out.println("--------------------------------");
        System.out.println("Adding evaluation documents...");

        Map<String, Integer> documentIds;

        try {

            documentIds = DemoCorpus.addDocuments(
                    repository,
                    databaseRepository
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not save evaluation documents.",
                    exception
            );
        }

        System.out.println(
                "Evaluation documents saved: " + documentIds.size()
        );

        System.out.println(
                "Total documents available: " + repository.count()
        );

        System.out.println("--------------------------------");

        SearchEngine searchEngine = new SearchEngine(repository);

        System.out.println("Loading or validating persisted search index...");

        searchEngine.loadOrBuildIndex();

        System.out.println("--------------------------------");

        SeekrConfig config = new SeekrConfig(
                10,
                5000,
                "SeekrBot/1.0"
        );

        CrawlerService crawler = new CrawlerService(
                config,
                repository
        );

        System.out.println("\nStarting crawler...");

        crawler.crawl("https://example.com");

        List<Document> changedDocuments =
                crawler.getChangedDocuments();

        System.out.println("--------------------------------");

        System.out.println(
                "Documents requiring indexing: "
                        + changedDocuments.size()
        );

        for (Document document : changedDocuments) {
            searchEngine.updateDocument(document);
        }

        System.out.println("--------------------------------");
        System.out.println("Incremental indexing completed.");

        System.out.println(
                "Total documents in repository: " + repository.count()
        );

        System.out.println("--------------------------------");

        List<EvaluationQuery> evaluationQueries = List.of(

                new EvaluationQuery(
                        "java programming",
                        Set.of(
                                documentIds.get("https://demo.seekr/java-programming"),
                                documentIds.get("https://demo.seekr/java-backend"),
                                documentIds.get("https://demo.seekr/java-python")
                        )
                ),

                new EvaluationQuery(
                        "python",
                        Set.of(
                                documentIds.get("https://demo.seekr/python-programming"),
                                documentIds.get("https://demo.seekr/java-python")
                        )
                ),

                new EvaluationQuery(
                        "coffee",
                        Set.of(
                                documentIds.get("https://demo.seekr/coffee")
                        )
                ),

                new EvaluationQuery(
                        "backend",
                        Set.of(
                                documentIds.get("https://demo.seekr/java-programming"),
                                documentIds.get("https://demo.seekr/java-backend"),
                                documentIds.get("https://demo.seekr/java-python")
                        )
                ),

                new EvaluationQuery(
                        "artificial intelligence",
                        Set.of(
                                documentIds.get("https://demo.seekr/python-programming"),
                                documentIds.get("https://demo.seekr/java-python")
                        )
                )
        );

        SearchEvaluator evaluator = new SearchEvaluator();

        int evaluationCutoff = 5;

        System.out.println("--------------------------------");
        System.out.println("MULTI-QUERY SEARCH EVALUATION");
        System.out.println("Evaluation queries: " + evaluationQueries.size());
        System.out.println("Evaluation cutoff: " + evaluationCutoff);
        System.out.println("--------------------------------");

        for (RankingStrategy strategy : RankingStrategy.values()) {

            evaluateStrategy(
                    searchEngine,
                    evaluator,
                    evaluationQueries,
                    strategy,
                    evaluationCutoff
            );
        }

        System.out.println("\n================================");
        System.out.println("       SEEKR SESSION COMPLETE");
        System.out.println("================================");
    }

    private void evaluateStrategy(
            SearchEngine searchEngine,
            SearchEvaluator evaluator,
            List<EvaluationQuery> queries,
            RankingStrategy strategy,
            int k
    ) {

        searchEngine.setRankingStrategy(strategy);

        double totalPrecision = 0.0;
        double totalRecall = 0.0;
        double totalReciprocalRank = 0.0;

        System.out.println();
        System.out.println("RANKING STRATEGY: " + strategy);
        System.out.println("--------------------------------");

        for (EvaluationQuery evaluationQuery : queries) {

            List<SearchResult> results = searchEngine.search(
                    evaluationQuery.getQuery()
            );

            SearchEvaluation evaluation = evaluator.evaluate(
                    results,
                    evaluationQuery.getRelevantDocumentIds(),
                    k
            );

            totalPrecision += evaluation.getPrecisionAtK();
            totalRecall += evaluation.getRecallAtK();
            totalReciprocalRank += evaluation.getReciprocalRankAtK();

            System.out.println();
            System.out.println("Query: " + evaluationQuery.getQuery());

            System.out.printf(
                    "Precision@%d: %.4f%n",
                    k,
                    evaluation.getPrecisionAtK()
            );

            System.out.printf(
                    "Recall@%d: %.4f%n",
                    k,
                    evaluation.getRecallAtK()
            );

            System.out.printf(
                    "Reciprocal Rank@%d: %.4f%n",
                    k,
                    evaluation.getReciprocalRankAtK()
            );

            System.out.println("\nSEARCH RESULTS:");

            int rank = 1;

            for (SearchResult result : results) {

                System.out.println("--------------------------------");
                System.out.println("Rank: " + rank++);
                System.out.println("Title: " + result.getTitle());
                System.out.println("Document ID: " + result.getDocumentId());

                System.out.printf(
                        "Score: %.4f%n",
                        result.getScore()
                );

                System.out.println("URL: " + result.getUrl());
                System.out.println("Snippet: " + result.getSnippet());
            }

            System.out.println("--------------------------------");
        }

        int queryCount = queries.size();

        System.out.println();
        System.out.println("AVERAGE METRICS FOR " + strategy);
        System.out.println("--------------------------------");

        System.out.printf(
                "Mean Precision@%d: %.4f%n",
                k,
                totalPrecision / queryCount
        );

        System.out.printf(
                "Mean Recall@%d: %.4f%n",
                k,
                totalRecall / queryCount
        );

        System.out.printf(
                "Mean Reciprocal Rank@%d: %.4f%n",
                k,
                totalReciprocalRank / queryCount
        );

        System.out.println("--------------------------------");
    }
}
