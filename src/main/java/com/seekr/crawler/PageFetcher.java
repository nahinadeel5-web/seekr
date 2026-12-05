
package com.seekr.crawler;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class PageFetcher {

    private final HttpClient httpClient;
    private final String userAgent;
    private final int timeoutSeconds;

    public PageFetcher(String userAgent, int timeoutSeconds) {

        this.userAgent = userAgent;
        this.timeoutSeconds = timeoutSeconds;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeoutSeconds))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public CrawlResult fetch(String url) {

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("User-Agent", userAgent)
                    .header("Accept", "text/html")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            String contentType = response.headers()
                    .firstValue("Content-Type")
                    .orElse("");

            if (!contentType.toLowerCase().contains("text/html")) {
                return new CrawlResult(
                        url,
                        response.statusCode(),
                        null,
                        "The response is not HTML."
                );
            }

            return new CrawlResult(
                    url,
                    response.statusCode(),
                    response.body(),
                    null
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            return new CrawlResult(
                    url,
                    0,
                    null,
                    "Request was interrupted."
            );

        } catch (IOException | IllegalArgumentException exception) {

            return new CrawlResult(
                    url,
                    0,
                    null,
                    exception.getMessage()
            );
        }
    }
}
