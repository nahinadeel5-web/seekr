
package com.seekr.crawler;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RobotsCheckerAdvancedTest {

    private static final String USER_AGENT = "SeekrTestBot";

    @Test
    void shouldPreferMatchingUserAgentGroup() throws Exception {

        try (TestServer server = new TestServer(
                """
                User-agent: *
                Disallow: /

                User-agent: SeekrTestBot
                Allow: /public/
                Disallow: /private/
                """
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertTrue(
                    checker.isAllowed(server.url("/public/page"))
            );

            assertFalse(
                    checker.isAllowed(server.url("/private/page"))
            );
        }
    }

    @Test
    void shouldRespectEndOfUrlMarker() throws Exception {

        try (TestServer server = new TestServer(
                """
                User-agent: *
                Disallow: /download$
                """
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertFalse(
                    checker.isAllowed(server.url("/download"))
            );

            assertTrue(
                    checker.isAllowed(server.url("/download/file"))
            );
        }
    }

    @Test
    void shouldPreferAllowWhenRulesHaveEqualSpecificity()
            throws Exception {

        try (TestServer server = new TestServer(
                """
                User-agent: *
                Disallow: /shared/
                Allow: /shared/
                """
        )) {

            RobotsChecker checker = new RobotsChecker(USER_AGENT);

            assertTrue(
                    checker.isAllowed(server.url("/shared/page"))
            );
        }
    }

    private static class TestServer implements AutoCloseable {

        private final HttpServer server;

        TestServer(String robotsContent) throws IOException {

            server = HttpServer.create(
                    new InetSocketAddress("127.0.0.1", 0),
                    0
            );

            server.createContext("/robots.txt", exchange -> {

                byte[] response = robotsContent.getBytes(
                        StandardCharsets.UTF_8
                );

                exchange.sendResponseHeaders(200, response.length);

                try (var output = exchange.getResponseBody()) {
                    output.write(response);
                }
            });

            server.start();
        }

        String url(String path) {

            return "http://127.0.0.1:"
                    + server.getAddress().getPort()
                    + path;
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }
}
