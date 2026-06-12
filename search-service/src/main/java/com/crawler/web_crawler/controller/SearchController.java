package com.crawler.web_crawler.controller;

import com.crawler.web_crawler.entity.PageEntity;
import com.crawler.web_crawler.repository.PageRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.stream.Collectors;

@RestController
public class SearchController {

    private final PageRepository pageRepository;

    public SearchController(PageRepository pageRepository) {
        this.pageRepository = pageRepository;
    }

    @GetMapping("/search")
    public List<SearchResult> search(@RequestParam String q) {
        // Format query for Postgres to_tsquery syntax (e.g., "web crawler" -> "web & crawler")
        String formattedQuery = q.trim().replaceAll("\\s+", " & ");
        
        List<PageEntity> results = pageRepository.searchFullText(formattedQuery);
        
        return results.stream()
                .map(page -> new SearchResult(page.getTitle(), page.getUrl(), page.getDescription()))
                .collect(Collectors.toList());
    }

    // Small inner DTO record for clean JSON output representation
    public record SearchResult(String title, String url, String description) {}
}
