
package com.seekr.config;

public class SeekrConfig {

    private final int maxPages;
    private final int connectionTimeout;
    private final String userAgent;
    private final int workerCount;

    // Existing constructor remains compatible.
    public SeekrConfig(
            int maxPages,
            int connectionTimeout,
            String userAgent
    ) {
        this(
                maxPages,
                connectionTimeout,
                userAgent,
                3
        );
    }

    public SeekrConfig(
            int maxPages,
            int connectionTimeout,
            String userAgent,
            int workerCount
    ) {

        if (maxPages < 1) {
            throw new IllegalArgumentException(
                    "Maximum pages must be at least 1."
            );
        }

        if (connectionTimeout < 1) {
            throw new IllegalArgumentException(
                    "Connection timeout must be at least 1."
            );
        }

        if (workerCount < 1 || workerCount > 10) {
            throw new IllegalArgumentException(
                    "Worker count must be between 1 and 10."
            );
        }

        this.maxPages = maxPages;
        this.connectionTimeout = connectionTimeout;
        this.userAgent = userAgent;
        this.workerCount = workerCount;
    }

    public int getMaxPages() {
        return maxPages;
    }

    public int getConnectionTimeout() {
        return connectionTimeout;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public int getWorkerCount() {
        return workerCount;
    }
}
