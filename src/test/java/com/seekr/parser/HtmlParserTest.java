
package com.seekr.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HtmlParserTest {

    private HtmlParser htmlParser;

    @BeforeEach
    void setUp() {
        htmlParser = new HtmlParser();
    }

    @Test
    void shouldExtractPageTitle() {

        String html = """
                <html>
                    <head>
                        <title>Seekr Search Engine</title>
                    </head>
                    <body>
                        <h1>Welcome to Seekr</h1>
                    </body>
                </html>
                """;

        ParsedPage page = htmlParser.parse(
                "https://example.com/",
                html
        );

        assertEquals("Seekr Search Engine", page.getTitle());
    }

    @Test
    void shouldExtractVisibleBodyText() {

        String html = """
                <html>
                    <head>
                        <title>Test Page</title>
                    </head>
                    <body>
                        <h1>Welcome to Seekr</h1>
                        <p>This is a search engine project.</p>
                    </body>
                </html>
                """;

        ParsedPage page = htmlParser.parse(
                "https://example.com/",
                html
        );

        assertTrue(page.getText().contains("Welcome to Seekr"));
        assertTrue(page.getText().contains(
                "This is a search engine project."
        ));
    }

    @Test
    void shouldRemoveUnwantedHtmlElements() {

        String html = """
                <html>
                    <head>
                        <title>Clean Page</title>
                        <style>.hidden { display: none; }</style>
                    </head>
                    <body>
                        <nav>Navigation content</nav>
                        <main>
                            <h1>Useful content</h1>
                            <p>Important information.</p>
                        </main>
                        <script>secretScript()</script>
                        <noscript>Fallback content</noscript>
                        <svg><text>SVG content</text></svg>
                        <iframe>Embedded content</iframe>
                        <footer>Footer content</footer>
                    </body>
                </html>
                """;

        ParsedPage page = htmlParser.parse(
                "https://example.com/",
                html
        );

        String text = page.getText();

        assertTrue(text.contains("Useful content"));
        assertTrue(text.contains("Important information."));

        assertFalse(text.contains("Navigation content"));
        assertFalse(text.contains("Footer content"));
        assertFalse(text.contains("secretScript"));
        assertFalse(text.contains("Fallback content"));
        assertFalse(text.contains("SVG content"));
        assertFalse(text.contains("Embedded content"));
    }

    @Test
    void shouldResolveRelativeLinksIntoAbsoluteUrls() {

        String html = """
                <html>
                    <body>
                        <a href="/about">About</a>
                        <a href="contact">Contact</a>
                    </body>
                </html>
                """;

        ParsedPage page = htmlParser.parse(
                "https://example.com/articles/",
                html
        );

        assertTrue(page.getLinks().contains(
                "https://example.com/about"
        ));

        assertTrue(page.getLinks().contains(
                "https://example.com/articles/contact"
        ));
    }

    @Test
    void shouldIgnoreInvalidAndUnsupportedLinks() {

        String html = """
                <html>
                    <body>
                        <a href="https://example.com/about">Valid</a>
                        <a href="mailto:test@example.com">Email</a>
                        <a href="javascript:void(0)">JavaScript</a>
                        <a href="#section">Fragment</a>
                    </body>
                </html>
                """;

        ParsedPage page = htmlParser.parse(
                "https://example.com/",
                html
        );

        assertTrue(page.getLinks().contains(
                "https://example.com/about"
        ));

        assertFalse(page.getLinks().stream()
                .anyMatch(link -> link.startsWith("mailto:")));

        assertFalse(page.getLinks().stream()
                .anyMatch(link -> link.startsWith("javascript:")));
    }

    @Test
    void shouldRemoveDuplicateLinks() {

        String html = """
                <html>
                    <body>
                        <a href="/about">About</a>
                        <a href="/about">About again</a>
                        <a href="https://example.com/about">Absolute link</a>
                    </body>
                </html>
                """;

        ParsedPage page = htmlParser.parse(
                "https://example.com/",
                html
        );

        assertEquals(
                1,
                page.getLinks().stream()
                        .filter(link -> link.equals(
                                "https://example.com/about"
                        ))
                        .count()
        );
    }

    @Test
    void shouldPreserveOriginalPageUrl() {

        String originalUrl = "https://example.com/articles/java";

        ParsedPage page = htmlParser.parse(
                originalUrl,
                "<html><body><p>Java content</p></body></html>"
        );

        assertEquals(originalUrl, page.getUrl());
    }

    @Test
    void shouldHandleEmptyHtml() {

        ParsedPage page = htmlParser.parse(
                "https://example.com/",
                ""
        );

        assertEquals("", page.getTitle());
        assertEquals("", page.getText());
        assertTrue(page.getLinks().isEmpty());
    }
}
