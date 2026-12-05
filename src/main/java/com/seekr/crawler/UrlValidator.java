
package com.seekr.crawler;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

public class UrlValidator {

    public boolean isValid(String url) {

        if (url == null || url.isBlank()) {
            return false;
        }

        try {
            URI uri = new URI(url.trim()).normalize();

            String scheme = uri.getScheme();

            if (scheme == null) {
                return false;
            }

            scheme = scheme.toLowerCase(Locale.ROOT);

            if (!scheme.equals("http") && !scheme.equals("https")) {
                return false;
            }

            if (uri.getHost() == null || uri.getHost().isBlank()) {
                return false;
            }

            if (uri.getUserInfo() != null) {
                return false;
            }

            return true;

        } catch (URISyntaxException exception) {
            return false;
        }
    }

    public String normalize(String url) {

        if (!isValid(url)) {
            throw new IllegalArgumentException("Invalid URL: " + url);
        }

        URI uri = URI.create(url.trim()).normalize();

        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost().toLowerCase(Locale.ROOT);

        int port = uri.getPort();

        if ((scheme.equals("http") && port == 80)
                || (scheme.equals("https") && port == 443)) {
            port = -1;
        }

        try {
            return new URI(
                    scheme,
                    null,
                    host,
                    port,
                    uri.getRawPath(),
                    uri.getRawQuery(),
                    null
            ).toASCIIString();

        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Could not normalize URL", exception);
        }
    }
}
