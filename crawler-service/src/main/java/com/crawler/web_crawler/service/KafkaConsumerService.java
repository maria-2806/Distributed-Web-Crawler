package com.crawler.web_crawler.service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumerService {

    private final CrawlService crawlService;

    public KafkaConsumerService(CrawlService crawlService) {
        this.crawlService = crawlService;
    }

    @KafkaListener(topics = "url-queue", groupId = "crawler-group")
    public void consume(String url) {
        System.out.println("Kafka received URL: " + url);
        crawlService.processUrl(url);
    }
}
