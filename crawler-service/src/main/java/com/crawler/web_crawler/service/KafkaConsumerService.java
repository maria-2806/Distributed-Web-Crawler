package com.crawler.web_crawler.service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumerService {

    private final CrawlService crawlService;

    public KafkaConsumerService(CrawlService crawlService) {
        this.crawlService = crawlService;
    }

    @KafkaListener(topics = "url-queue", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeDefaultPriority(String url) {
        System.out.println("📥 [DEFAULT PRIORITY] Kafka received URL: " + url);
        try {
            crawlService.processUrl(url);
        } catch (Throwable t) {
            System.err.println("❌ Error in default priority listener for URL " + url + ": " + t.getClass().getName() + " - " + t.getMessage());
            t.printStackTrace();
            throw t;
        }
    }

    @KafkaListener(topics = "url-queue-high", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeHighPriority(String url) {
        System.out.println("🔥 [HIGH PRIORITY] Kafka received URL: " + url);
        try {
            crawlService.processUrl(url);
        } catch (Throwable t) {
            System.err.println("❌ Error in high priority listener for URL " + url + ": " + t.getClass().getName() + " - " + t.getMessage());
            t.printStackTrace();
            throw t;
        }
    }
}
