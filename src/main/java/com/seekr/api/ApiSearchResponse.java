
package com.seekr.api;

import com.seekr.search.SearchResponse;
import com.seekr.search.SearchResult;

import java.util.List;

public class ApiSearchResponse {

    private final String query;
    private final int currentPage;
    private final int pageSize;
    private final int totalResults;
    private final int totalPages;
    private final boolean hasNextPage;
    private final boolean hasPreviousPage;
    private final List<SearchResult> results;

    public ApiSearchResponse(
            String query,
            SearchResponse searchResponse
    ) {

        this.query = query;
        this.currentPage = searchResponse.getCurrentPage();
        this.pageSize = searchResponse.getPageSize();
        this.totalResults = searchResponse.getTotalResults();
        this.totalPages = searchResponse.getTotalPages();
        this.hasNextPage = searchResponse.hasNextPage();
        this.hasPreviousPage = searchResponse.hasPreviousPage();
        this.results = List.copyOf(searchResponse.getResults());
    }

    public String getQuery() {
        return query;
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

    public boolean isHasNextPage() {
        return hasNextPage;
    }

    public boolean isHasPreviousPage() {
        return hasPreviousPage;
    }

    public List<SearchResult> getResults() {
        return results;
    }
}
