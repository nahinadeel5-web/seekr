
package com.seekr.search;

import java.util.Set;

public class EvaluationQuery {

    private final String query;
    private final Set<Integer> relevantDocumentIds;

    public EvaluationQuery(
            String query,
            Set<Integer> relevantDocumentIds
    ) {

        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Query cannot be empty."
            );
        }

        if (relevantDocumentIds == null
                || relevantDocumentIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Relevant document IDs cannot be empty."
            );
        }

        this.query = query;
        this.relevantDocumentIds = Set.copyOf(
                relevantDocumentIds
        );
    }

    public String getQuery() {
        return query;
    }

    public Set<Integer> getRelevantDocumentIds() {
        return relevantDocumentIds;
    }
}
