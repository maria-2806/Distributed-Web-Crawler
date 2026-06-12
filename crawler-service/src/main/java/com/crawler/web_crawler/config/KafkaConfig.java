package com.crawler.web_crawler.config;

import com.crawler.web_crawler.exception.PermanentCrawlException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    public static final String TOPIC_DEFAULT = "url-queue";
    public static final String TOPIC_HIGH = "url-queue-high";
    public static final String TOPIC_DEFAULT_DLT = "url-queue-dlt";
    public static final String TOPIC_HIGH_DLT = "url-queue-high-dlt";

    @Bean
    public NewTopic defaultTopic() {
        return TopicBuilder.name(TOPIC_DEFAULT)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic highPriorityTopic() {
        return TopicBuilder.name(TOPIC_HIGH)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic defaultDltTopic() {
        return TopicBuilder.name(TOPIC_DEFAULT_DLT)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic highDltTopic() {
        return TopicBuilder.name(TOPIC_HIGH_DLT)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public CommonErrorHandler errorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        // Create the DLT recoverer
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);
        
        // Create error handler with 3 retries (total 4 attempts) and 1-second backoff
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3));
        
        // Classify exceptions: Permanent exceptions will not trigger retries and go straight to DLT
        errorHandler.addNotRetryableExceptions(PermanentCrawlException.class);
        
        return errorHandler;
    }
}
