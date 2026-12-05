
package com.seekr.search;

import java.util.List;

public class SearchResponse {

    private final List<SearchResult> results;
    private final int currentPage;
    private final int pageSize;
    private final int totalResults;
    private final int totalPages;

    public SearchResponse(
            List<SearchResult> results,
            int currentPage,
            int pageSize,
            int totalResults
    ) {
        this.results = List.copyOf(results);
        this.currentPage = currentPage;
        this.pageSize = pageSize;
        this.totalResults = totalResults;

        this.totalPages = totalResults == 0
                ? 0
                : (int) Math.ceil(
                        (double) totalResults / pageSize
                );
    }

    public List<SearchResult> getResults() {
        return results;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public int getPageSize() {
        return pageSize;
    }

    public int getTotalResults() {
        return totalResults;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public boolean hasNextPage() {
        return currentPage < totalPages;
    }

    public boolean hasPreviousPage() {
        return currentPage > 1;
    }

    public boolean hasResults() {
        return !results.isEmpty();
    }
}
