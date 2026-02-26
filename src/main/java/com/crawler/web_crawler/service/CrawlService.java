package com.crawler.web_crawler.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;
import org.redisson.api.RBloomFilter;
import org.springframework.stereotype.Service;
import org.redisson.api.RedissonClient;
import com.crawler.web_crawler.entity.PageEntity;
import com.crawler.web_crawler.model.PageData;
import com.crawler.web_crawler.repository.PageRepository;

@Service
public class CrawlService {

    private final PageRepository pageRepository;
    private final RBloomFilter<String> urlBloomFilter;
    private final KafkaProducerService kafkaProducerService; 
    private final RedissonClient redissonClient;
    
    public CrawlService(PageRepository pageRepository, 
                        RBloomFilter<String> urlBloomFilter, 
                        KafkaProducerService kafkaProducerService) {
        this.pageRepository = pageRepository;
        this.urlBloomFilter = urlBloomFilter;
        this.kafkaProducerService = kafkaProducerService;
        this.redissonClient = redissonClient; 
    }
    private boolean isPoliteToCrawl(String url) {
    try {
        String domain = java.net.URI.create(url).getHost();        
        String redisKey = "rate-limit:" + domain;
        
        // Use Redis to see if we've hit this domain in the last 2 seconds
        Boolean recentlyVisited = redissonClient.getBucket(redisKey).isExists();
        
        if (recentlyVisited) {
            return false; // Not polite yet!
        }
        
        // Set a "Lock" for 2 seconds for this domain
        redissonClient.getBucket(redisKey).set("locked", java.time.Duration.ofSeconds(2));
        return true;
        
    } catch (Exception e) {
        return false;
    }
    }
    public void processUrl(String url) {
        if (urlBloomFilter.contains(url)) return;

    if (!isPoliteToCrawl(url)) {
        // Not time yet? Push it back to Kafka to process later
        kafkaProducerService.sendUrl(url);
        return;
    }

        try {
            PageData data = crawl(url);

            // 2. Save the current page to Postgres
            PageEntity entity = PageEntity.builder()
                    .url(data.getUrl())
                    .title(data.getTitle())
                    .description(data.getDescription())
                    .content(data.getTextContent())
                    .crawledAt(LocalDateTime.now())
                    .build();
            pageRepository.save(entity);

            // 3. Mark as visited in Bloom Filter
            urlBloomFilter.add(url);

            // 4. Feed the discovered links back into Kafka
            for (String discoveredLink : data.getDiscoveredLinks()) {
                // Only send links from the same domain to avoid crawling the whole internet at once!
                if (discoveredLink.contains("wikipedia.org")) { 
                    kafkaProducerService.sendUrl(discoveredLink);
                }
            }

            System.out.println("✅ Indexed and queued links for: " + url);

        } catch (Exception e) {
            System.err.println("❌ Failed " + url + ": " + e.getMessage());
        }
    }
    public PageData crawl(String url) throws IOException {
        // 1. Connect and download the HTML
        // We set a User-Agent so websites know we are a (polite) crawler
        Document doc = Jsoup.connect(url)
                .userAgent("MySimpleCrawler/1.0")
                .get();

        // 2. Extract specific metadata
        String title = doc.title();
        String description = doc.select("meta[name=description]").attr("content");
        String bodyText = doc.body().text();

        // 3. Find all <a> tags with href attributes
        Elements links = doc.select("a[href]");
        
        // 4. Convert elements to a Set of absolute URLs
        Set<String> discoveredLinks = links.stream()
                .map(link -> link.attr("abs:href")) // "abs:" ensures we get full URLs like https://...
                .filter(link -> !link.isEmpty())
                .collect(Collectors.toSet());

        // 5. Build and return our data object
        return PageData.builder()
                .url(url)
                .title(title)
                .description(description)
                .textContent(bodyText)
                .discoveredLinks(discoveredLinks)
                .build();
    }
}