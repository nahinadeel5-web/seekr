
package com.seekr.crawler;

import java.time.LocalDateTime;

public class CrawlResult {

    private final String url;
    private final int statusCode;
    private final String html;
    private final String errorMessage;
    private final LocalDateTime crawledAt;

    public CrawlResult(
            String url,
            int statusCode,
            String html,
            String errorMessage
    ) {
        this.url = url;
        this.statusCode = statusCode;
        this.html = html;
        this.errorMessage = errorMessage;
        this.crawledAt = LocalDateTime.now();
    }

    public String getUrl() {
        return url;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getHtml() {
        return html;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public LocalDateTime getCrawledAt() {
        return crawledAt;
    }

    public boolean isSuccessful() {
        return statusCode >= 200 && statusCode < 300
                && errorMessage == null;
    }
}
