package com.crawler.web_crawler.model;

import lombok.Builder;
import lombok.Data;
import java.util.Set;

@Data
@Builder
public class PageData {
    private String url;
    private String title;
    private String description;
    private String textContent;
    private Set<String> discoveredLinks;
}