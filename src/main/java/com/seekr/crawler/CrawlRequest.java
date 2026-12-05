
package com.seekr.crawler;

import java.time.LocalDateTime;

public class CrawlRequest {

    private final String url;
    private final LocalDateTime requestedAt;
    private CrawlStatus status;

    public CrawlRequest(String url) {
        this.url = url;
        this.requestedAt = LocalDateTime.now();
        this.status = CrawlStatus.PENDING;
    }

    public String getUrl() {
        return url;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public CrawlStatus getStatus() {
        return status;
    }

    public void setStatus(CrawlStatus status) {
        this.status = status;
    }
}
