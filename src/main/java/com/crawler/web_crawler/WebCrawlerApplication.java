package com.crawler.web_crawler;

import com.crawler.web_crawler.model.PageData;
import com.crawler.web_crawler.service.CrawlService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class WebCrawlerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebCrawlerApplication.class, args);
    }

    @Bean
    public CommandLineRunner run(CrawlService crawlService) {
        return args -> {
            System.out.println("Starting Test Crawl...");
            try {
                PageData data = crawlService.crawl("https://en.wikipedia.org/wiki/Web_crawler");
                System.out.println("Title: " + data.getTitle());
                System.out.println("Found " + data.getDiscoveredLinks().size() + " links!");
            } catch (Exception e) {
                System.err.println("Crawl failed: " + e.getMessage());
            }
        };
    }
}