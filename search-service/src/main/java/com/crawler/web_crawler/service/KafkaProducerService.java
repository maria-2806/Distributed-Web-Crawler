package com.crawler.web_crawler.service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {

    private final KafkaTemplate<String, String> kafkaTemplate;
    public KafkaProducerService(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendUrl(String url) {
        String topic = getTopicForUrl(url);
        kafkaTemplate.send(topic, url);
    }

    private String getTopicForUrl(String url) {
        try {
            java.net.URI uri = java.net.URI.create(url);
            String host = uri.getHost();
            if (host != null) {
                String domain = host.startsWith("www.") ? host.substring(4) : host;
                if (domain.endsWith(".edu") || domain.endsWith(".gov")) {
                    return "url-queue-high";
                }
            }
        } catch (Exception e) {
            // Fallback to default queue on parsing errors
        }
        return "url-queue";
    }
}
