
package com.seekr.crawler;

import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

public class CrawlFrontier {

    private final BlockingQueue<String> urlQueue;
    private final Set<String> discoveredUrls;
    private final UrlValidator urlValidator;

    public CrawlFrontier() {

        this.urlQueue = new LinkedBlockingQueue<>();
        this.discoveredUrls = ConcurrentHashMap.newKeySet();
        this.urlValidator = new UrlValidator();
    }

    public boolean addUrl(String url) {

        if (!urlValidator.isValid(url)) {
            return false;
        }

        String normalizedUrl = urlValidator.normalize(url);

        if (!discoveredUrls.add(normalizedUrl)) {
            return false;
        }

        return urlQueue.offer(normalizedUrl);
    }

    public String getNextUrl() {
        return urlQueue.poll();
    }

    public boolean hasNext() {
        return !urlQueue.isEmpty();
    }

    public int getQueueSize() {
        return urlQueue.size();
    }

    public int getDiscoveredCount() {
        return discoveredUrls.size();
    }

    // Clears all state before a new crawl session.
    public void clear() {
        urlQueue.clear();
        discoveredUrls.clear();
    }
}
