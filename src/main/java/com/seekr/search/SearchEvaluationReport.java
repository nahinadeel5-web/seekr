
package com.seekr.search;

public class SearchEvaluationReport {

    private final RankingStrategy strategy;
    private final String query;
    private final SearchEvaluation evaluation;

    public SearchEvaluationReport(
            RankingStrategy strategy,
            String query,
            SearchEvaluation evaluation
    ) {

        this.strategy = strategy;
        this.query = query;
        this.evaluation = evaluation;
    }

    public RankingStrategy getStrategy() {
        return strategy;
    }

    public String getQuery() {
        return query;
    }

    public SearchEvaluation getEvaluation() {
        return evaluation;
    }
}
