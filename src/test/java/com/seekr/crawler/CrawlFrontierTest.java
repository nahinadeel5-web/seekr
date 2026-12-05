
package com.seekr.crawler;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CrawlFrontierTest {

    @Test
    void addsValidUrlToQueue() {
        CrawlFrontier frontier = new CrawlFrontier();

        assertTrue(frontier.addUrl("https://example.com"));
        assertEquals(1, frontier.getQueueSize());
        assertTrue(frontier.hasNext());
    }

    @Test
    void rejectsInvalidUrls() {
        CrawlFrontier frontier = new CrawlFrontier();

        assertFalse(frontier.addUrl("not-a-url"));
        assertFalse(frontier.addUrl(null));
        assertFalse(frontier.addUrl(""));

        assertEquals(0, frontier.getQueueSize());
    }

    @Test
    void preventsDuplicateUrls() {
        CrawlFrontier frontier = new CrawlFrontier();

        assertTrue(frontier.addUrl("https://example.com"));
        assertFalse(frontier.addUrl("https://example.com"));

        assertEquals(1, frontier.getQueueSize());
        assertEquals(1, frontier.getDiscoveredCount());
    }

    @Test
    void preventsDuplicatesAfterNormalization() {
        CrawlFrontier frontier = new CrawlFrontier();

        assertTrue(frontier.addUrl("https://EXAMPLE.com:443/page"));
        assertFalse(frontier.addUrl("https://example.com/page"));

        assertEquals(1, frontier.getQueueSize());
    }

    @Test
    void retrievesUrlsInFifoOrder() {
        CrawlFrontier frontier = new CrawlFrontier();

        frontier.addUrl("https://example.com/first");
        frontier.addUrl("https://example.com/second");
        frontier.addUrl("https://example.com/third");

        assertEquals(
                "https://example.com/first",
                frontier.getNextUrl()
        );

        assertEquals(
                "https://example.com/second",
                frontier.getNextUrl()
        );

        assertEquals(
                "https://example.com/third",
                frontier.getNextUrl()
        );
    }

    @Test
    void returnsNullWhenQueueIsEmpty() {
        CrawlFrontier frontier = new CrawlFrontier();

        assertNull(frontier.getNextUrl());
        assertFalse(frontier.hasNext());
    }

    @Test
    void updatesQueueSizeWhenUrlsAreRetrieved() {
        CrawlFrontier frontier = new CrawlFrontier();

        frontier.addUrl("https://example.com/one");
        frontier.addUrl("https://example.com/two");

        assertEquals(2, frontier.getQueueSize());

        frontier.getNextUrl();

        assertEquals(1, frontier.getQueueSize());
        assertTrue(frontier.hasNext());
    }

    @Test
    void tracksDiscoveredUrls() {
        CrawlFrontier frontier = new CrawlFrontier();

        frontier.addUrl("https://example.com/one");
        frontier.addUrl("https://example.com/two");

        frontier.getNextUrl();

        assertEquals(2, frontier.getDiscoveredCount());
    }
}
