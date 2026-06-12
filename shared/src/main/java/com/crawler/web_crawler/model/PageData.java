package com.crawler.web_crawler.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageData {
    private String url;
    private String title;
    private String description;
    private String textContent;
    private Set<String> discoveredLinks;
}
