
package com.seekr.parser;

import com.seekr.crawler.UrlValidator;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class HtmlParser {

    private final UrlValidator urlValidator;

    public HtmlParser() {
        this.urlValidator = new UrlValidator();
    }

    public ParsedPage parse(String url, String html) {

        Document document = Jsoup.parse(html, url);

        // Remove elements that are not useful as page content.
        document.select(
                "script, style, noscript, svg, iframe, nav, footer"
        ).remove();

        String title = document.title();

        String text = document.body() != null
                ? document.body().text()
                : "";

        List<String> links = new ArrayList<>();

        Elements anchorElements = document.select("a[href]");

        for (Element element : anchorElements) {

            String absoluteUrl = element.absUrl("href");

            if (urlValidator.isValid(absoluteUrl)
                    && !links.contains(absoluteUrl)) {

                links.add(urlValidator.normalize(absoluteUrl));
            }
        }

        return new ParsedPage(
                url,
                title,
                text,
                links
        );
    }
}
