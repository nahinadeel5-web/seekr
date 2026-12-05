
package com.seekr.crawler;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RobotsCheckerTest {

    private static final String USER_AGENT = "SeekrTestBot";

    @Test
    void shouldBlockDisallowedPaths() throws Exception {

        try (TestRobotsServer server = new TestRobotsServer(
                """
                User-agent: *
                Disallow: /private/
                """
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertFalse(
                    checker.isAllowed(server.url("/private/secret"))
            );

            assertTrue(
                    checker.isAllowed(server.url("/public/page"))
            );
        }
    }

    @Test
    void shouldAllowMoreSpecificAllowRule() throws Exception {

        try (TestRobotsServer server = new TestRobotsServer(
                """
                User-agent: *
                Disallow: /private/
                Allow: /private/public/
                """
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertFalse(
                    checker.isAllowed(server.url("/private/secret"))
            );

            assertTrue(
                    checker.isAllowed(server.url("/private/public/page"))
            );
        }
    }

    @Test
    void shouldRespectWildcardRules() throws Exception {

        try (TestRobotsServer server = new TestRobotsServer(
                """
                User-agent: *
                Disallow: /private/*
                """
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertFalse(
                    checker.isAllowed(server.url("/private/secret"))
            );

            assertFalse(
                    checker.isAllowed(server.url("/private/files/report"))
            );

            assertTrue(
                    checker.isAllowed(server.url("/public/page"))
            );
        }
    }

    @Test
    void shouldCacheRobotsTxtForSameOrigin() throws Exception {

        try (TestRobotsServer server = new TestRobotsServer(
                """
                User-agent: *
                Disallow: /private/
                """
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertTrue(
                    checker.isAllowed(server.url("/public/first"))
            );

            assertTrue(
                    checker.isAllowed(server.url("/public/second"))
            );

            assertFalse(
                    checker.isAllowed(server.url("/private/secret"))
            );

            assertEquals(
                    1,
                    server.getRequestCount(),
                    "robots.txt should only be downloaded once per origin."
            );
        }
    }

    @Test
    void shouldAllowAllPathsWhenRobotsTxtReturnsNotFound()
            throws Exception {

        try (TestRobotsServer server = new TestRobotsServer(
                404,
                ""
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertTrue(
                    checker.isAllowed(server.url("/private/secret"))
            );

            assertTrue(
                    checker.isAllowed(server.url("/public/page"))
            );

            assertEquals(1, server.getRequestCount());
        }
    }

    @Test
    void shouldBlockPathsWhenRobotsTxtCannotBeRetrieved()
            throws Exception {

        try (TestRobotsServer server = new TestRobotsServer(
                503,
                "Service unavailable."
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertFalse(
                    checker.isAllowed(server.url("/public/page"))
            );

            assertEquals(1, server.getRequestCount());
        }
    }

    private static class TestRobotsServer implements AutoCloseable {

        private final HttpServer server;
        private final AtomicInteger requestCount =
                new AtomicInteger();

        TestRobotsServer(String robotsContent) throws IOException {
            this(200, robotsContent);
        }

        TestRobotsServer(
                int responseStatus,
                String robotsContent
        ) throws IOException {

            server = HttpServer.create(
                    new InetSocketAddress("127.0.0.1", 0),
                    0
            );

            server.createContext("/robots.txt", exchange -> {

                requestCount.incrementAndGet();

                byte[] response = robotsContent.getBytes(
                        StandardCharsets.UTF_8
                );

                exchange.getResponseHeaders().set(
                        "Content-Type",
                        "text/plain; charset=UTF-8"
                );

                if (responseStatus == 404) {
                    exchange.sendResponseHeaders(404, -1);
                } else {
                    exchange.sendResponseHeaders(
                            responseStatus,
                            response.length
                    );

                    try (var output = exchange.getResponseBody()) {
                        output.write(response);
                    }
                }

                exchange.close();
            });

            server.start();
        }

        String url(String path) {

            return "http://127.0.0.1:"
                    + server.getAddress().getPort()
                    + path;
        }

        int getRequestCount() {
            return requestCount.get();
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }
}
