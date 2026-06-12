package com.crawler.web_crawler;

import com.crawler.web_crawler.service.KafkaProducerService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import java.util.TimeZone;

@SpringBootApplication
public class SearchApplication {

    static {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        SpringApplication.run(SearchApplication.class, args);
    }

    @Bean
    public CommandLineRunner run(KafkaProducerService kafkaProducerService) {
        return args -> {
            System.out.println("🚀 Search Application Online. Sending Seed URL to Kafka Frontier...");
            String seedUrl = "https://react.dev";
            kafkaProducerService.sendUrl(seedUrl);
            System.out.println("📥 Seed URL pushed to 'url-queue' from Search Coordinator.");
        };
    }
}
