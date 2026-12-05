
package com.seekr.search;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SearchEvaluator {

    public SearchEvaluation evaluate(
            List<SearchResult> results,
            Set<Integer> relevantDocumentIds,
            int k
    ) {

        if (results == null || relevantDocumentIds == null) {
            throw new IllegalArgumentException(
                    "Results and relevant document IDs cannot be null."
            );
        }

        if (k < 1) {
            throw new IllegalArgumentException(
                    "Evaluation cutoff must be at least 1."
            );
        }

        Set<Integer> relevantIds = new HashSet<>(
                relevantDocumentIds
        );

        int relevantReturned = 0;
        double reciprocalRank = 0.0;

        int limit = Math.min(k, results.size());

        for (int i = 0; i < limit; i++) {

            SearchResult result = results.get(i);

            if (relevantIds.contains(result.getDocumentId())) {

                relevantReturned++;

                if (reciprocalRank == 0.0) {
                    reciprocalRank = 1.0 / (i + 1);
                }
            }
        }

        double precision = (double) relevantReturned / k;

        double recall = relevantIds.isEmpty()
                ? 0.0
                : (double) relevantReturned / relevantIds.size();

        return new SearchEvaluation(
                precision,
                recall,
                reciprocalRank,
                limit,
                relevantReturned
        );
    }
}
