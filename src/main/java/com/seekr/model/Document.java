
package com.seekr.model;

import java.time.LocalDateTime;

public class Document {

    private final int id;
    private final String url;
    private final String title;
    private final String content;
    private final String contentHash;
    private final LocalDateTime indexedAt;

    // Existing constructor remains compatible.
    public Document(
            int id,
            String url,
            String title,
            String content
    ) {
        this(
                id,
                url,
                title,
                content,
                null
        );
    }

    public Document(
            int id,
            String url,
            String title,
            String content,
            String contentHash
    ) {

        this.id = id;
        this.url = url;
        this.title = title;
        this.content = content;
        this.contentHash = contentHash;
        this.indexedAt = LocalDateTime.now();
    }

    public int getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getContentHash() {
        return contentHash;
    }

    public LocalDateTime getIndexedAt() {
        return indexedAt;
    }
}
