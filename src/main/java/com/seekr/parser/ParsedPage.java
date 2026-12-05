
package com.seekr.parser;

import java.util.List;

public class ParsedPage {

    private final String url;
    private final String title;
    private final String text;
    private final List<String> links;

    public ParsedPage(
            String url,
            String title,
            String text,
            List<String> links
    ) {
        this.url = url;
        this.title = title;
        this.text = text;
        this.links = List.copyOf(links);
    }

    public String getUrl() {
        return url;
    }

    public String getTitle() {
        return title;
    }

    public String getText() {
        return text;
    }

    public List<String> getLinks() {
        return links;
    }
}
