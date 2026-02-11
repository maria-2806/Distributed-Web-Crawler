package com.crawler.web_crawler.service;

import com.crawler.web_crawler.model.PageData;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CrawlService {

    public PageData crawl(String url) throws IOException {
        // 1. Connect and download the HTML
        // We set a User-Agent so websites know we are a (polite) crawler
        Document doc = Jsoup.connect(url)
                .userAgent("MySimpleCrawler/1.0")
                .get();

        // 2. Extract specific metadata
        String title = doc.title();
        String description = doc.select("meta[name=description]").attr("content");
        String bodyText = doc.body().text();

        // 3. Find all <a> tags with href attributes
        Elements links = doc.select("a[href]");
        
        // 4. Convert elements to a Set of absolute URLs
        Set<String> discoveredLinks = links.stream()
                .map(link -> link.attr("abs:href")) // "abs:" ensures we get full URLs like https://...
                .filter(link -> !link.isEmpty())
                .collect(Collectors.toSet());

        // 5. Build and return our data object
        return PageData.builder()
                .url(url)
                .title(title)
                .description(description)
                .textContent(bodyText)
                .discoveredLinks(discoveredLinks)
                .build();
    }
}