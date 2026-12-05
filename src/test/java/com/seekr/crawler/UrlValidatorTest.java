
package com.seekr.crawler;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UrlValidatorTest {

    private final UrlValidator validator = new UrlValidator();

    @Test
    void acceptsValidHttpUrl() {
        assertTrue(validator.isValid("http://example.com"));
    }

    @Test
    void acceptsValidHttpsUrl() {
        assertTrue(validator.isValid("https://example.com/page"));
    }

    @Test
    void rejectsNullAndBlankUrls() {
        assertFalse(validator.isValid(null));
        assertFalse(validator.isValid(""));
        assertFalse(validator.isValid("   "));
    }

    @Test
    void rejectsUnsupportedProtocols() {
        assertFalse(validator.isValid("ftp://example.com"));
        assertFalse(validator.isValid("file:///example.txt"));
    }

    @Test
    void rejectsUrlsWithoutAHost() {
        assertFalse(validator.isValid("https:///page"));
        assertFalse(validator.isValid("https://"));
    }

    @Test
    void rejectsUrlsContainingUserCredentials() {
        assertFalse(validator.isValid("https://user:password@example.com"));
    }

    @Test
    void normalizesSchemeAndHostToLowercase() {
        assertEquals(
                "https://example.com/Page",
                validator.normalize("HTTPS://EXAMPLE.COM/Page")
        );
    }

    @Test
    void removesDefaultPorts() {
        assertEquals(
                "http://example.com/page",
                validator.normalize("http://example.com:80/page")
        );

        assertEquals(
                "https://example.com/page",
                validator.normalize("https://example.com:443/page")
        );
    }

    @Test
    void preservesNonDefaultPorts() {
        assertEquals(
                "https://example.com:8080/page",
                validator.normalize("https://example.com:8080/page")
        );
    }

    @Test
    void removesUrlFragments() {
        assertEquals(
                "https://example.com/page",
                validator.normalize("https://example.com/page#section")
        );
    }

    @Test
    void removesDotSegmentsFromPaths() {
        assertEquals(
                "https://example.com/about",
                validator.normalize("https://example.com/docs/../about")
        );
    }

    @Test
    void rejectsNormalizationOfInvalidUrls() {
        assertThrows(
                IllegalArgumentException.class,
                () -> validator.normalize("not-a-url")
        );
    }
}
