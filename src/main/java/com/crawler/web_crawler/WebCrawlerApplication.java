package com.crawler.web_crawler;

import com.crawler.web_crawler.service.KafkaProducerService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import java.util.TimeZone;

@SpringBootApplication
public class WebCrawlerApplication {

    public static void main(String[] args) {
        // Ensuring the JVM uses UTC to match our Postgres connection string
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(WebCrawlerApplication.class, args);
    }

    @Bean
    public CommandLineRunner run(KafkaProducerService kafkaProducerService) {
        return args -> {
            System.out.println("🚀 System Online. Sending Seed URL to Kafka Frontier...");
            
            String seedUrl = "https://en.wikipedia.org/wiki/Web_crawler";
            
            /* Instead of crawling here, we push to Kafka. 
               This triggers the KafkaConsumerService, which then calls 
               crawlService.processUrl() to save to Postgres.
            */
            kafkaProducerService.sendUrl(seedUrl);
            
            System.out.println("📥 Seed URL pushed to 'url-queue'. Workers will now begin discovery.");
        };
    }
}