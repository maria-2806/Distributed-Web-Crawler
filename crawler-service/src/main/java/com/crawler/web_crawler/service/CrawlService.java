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
    private final RobotsTxtService robotsTxtService;

    public CrawlService(PageRepository pageRepository,
            RBloomFilter<String> urlBloomFilter,
            KafkaProducerService kafkaProducerService,
            RedissonClient redissonClient,
            RobotsTxtService robotsTxtService) {
        this.pageRepository = pageRepository;
        this.urlBloomFilter = urlBloomFilter;
        this.kafkaProducerService = kafkaProducerService;
        this.redissonClient = redissonClient;
        this.robotsTxtService = robotsTxtService;
    }

    private String normalizeUrl(String url) {
        if (url == null)
            return null;
        try {
            java.net.URI uri = java.net.URI.create(url.trim());
            java.net.URI normalized = new java.net.URI(
                    uri.getScheme(),
                    uri.getAuthority(),
                    uri.getPath(),
                    uri.getQuery(),
                    null // Strip fragment / anchor
            );
            return normalized.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isValidTestDomain(String url) {
        try {
            String host = java.net.URI.create(url).getHost();
            if (host == null) return false;

            // Clean host strings (e.g., "en.wikipedia.org" -> "wikipedia.org")
            String domain = host.startsWith("www.") ? host.substring(4) : host;

            return domain.equals("wikipedia.org") || domain.endsWith(".wikipedia.org")
                    || domain.equals("quotes.toscrape.com")      // Great static site for testing scrapers
                    || domain.equals("news.ycombinator.com")     // Hacker News (super clean, lightweight external static HTML)
                    || domain.equals("react.dev")                // Built completely with dynamic elements/JS
                    || domain.equals("imdb.com")                 // Heavy script components
                    || domain.equals("github.com");              // Complex layout structures
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isPoliteToCrawl(String url) {
        try {
            String domain = java.net.URI.create(url).getHost();
            if (domain == null)
                return false;
            String redisKey = "rate-limit:" + domain;
            return redissonClient.getBucket(redisKey).trySet("locked", 2, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            return false;
        }
    }

    public void processUrl(String url) {
        String normalizedUrl = normalizeUrl(url);
        if (normalizedUrl == null)
            return;

        // 1. Fast path check: Bloom filter memory lookup
        if (urlBloomFilter.contains(normalizedUrl))
            return;

        // 2. Robots.txt Compliance Check (Run FIRST using normalized data)
        if (!robotsTxtService.isAllowed(normalizedUrl)) {
            System.out.println("🛑 Skipped (Forbidden by robots.txt): " + normalizedUrl);
            urlBloomFilter.add(normalizedUrl); // Mark seen so we never evaluate this forbidden path again
            return;
        }

        // 3. Politeness domain rate limiting
        if (!isPoliteToCrawl(normalizedUrl)) {
            try {
                Thread.sleep(500); // Free virtual thread carrier temporarily
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            kafkaProducerService.sendUrl(normalizedUrl);
            return;
        }

        // 4. Atomic reservation check
        if (!urlBloomFilter.add(normalizedUrl)) {
            return;
        }

        try {
            PageData data = crawl(normalizedUrl);

            // 5. Save metadata to Postgres
            PageEntity entity = PageEntity.builder()
                    .url(data.getUrl())
                    .title(data.getTitle())
                    .description(data.getDescription())
                    .content(data.getTextContent())
                    .crawledAt(LocalDateTime.now())
                    .build();
            pageRepository.save(entity);

            // 6. Loop discovered links back to Kafka Frontier
            for (String discoveredLink : data.getDiscoveredLinks()) {
                String normalizedLink = normalizeUrl(discoveredLink);
                if (normalizedLink != null && isValidTestDomain(normalizedLink)) {
                    kafkaProducerService.sendUrl(normalizedLink);
                }
            }

            System.out.println("✅ Indexed and queued links for: " + normalizedUrl);

        } catch (Exception e) {
            System.err.println("❌ Failed to process " + normalizedUrl + ": " + e.getMessage());
        }
    }

    public PageData crawl(String url) throws IOException {
        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("MySimpleCrawler/1.0")
                    .timeout(5000)
                    .get();

            String title = doc.title();
            String description = doc.select("meta[name=description]").attr("content");

            // Fallback: If description is empty, grab the first 150 characters of the body text
            if (description == null || description.isEmpty()) {
                String bodyText = doc.body().text();
                description = bodyText.length() > 150 ? bodyText.substring(0, 150) + "..." : bodyText;
            }
            String bodyText = doc.body().text();

            Elements links = doc.select("a[href]");
            Set<String> discoveredLinks = links.stream()
                    .map(link -> link.attr("abs:href"))
                    .filter(link -> !link.isEmpty())
                    .collect(Collectors.toSet());

            return PageData.builder()
                    .url(url)
                    .title(title)
                    .description(description)
                    .textContent(bodyText)
                    .discoveredLinks(discoveredLinks)
                    .build();
        } catch (Exception e) {
            System.out.println(
                    "⚠️ Network crawl failed (" + e.getMessage() + "). Using offline mock content for: " + url);
            return getMockPageData(url);
        }
    }

    private PageData getMockPageData(String url) {
        String title = url.substring(url.lastIndexOf("/") + 1).replace("_", " ");
        Set<String> mockLinks = Set.of(
                "https://en.wikipedia.org/wiki/Web_crawler",
                "https://en.wikipedia.org/wiki/Search_engine",
                "https://en.wikipedia.org/wiki/Internet_bot",
                "https://en.wikipedia.org/wiki/Robot_exclusion_standard",
                "https://en.wikipedia.org/wiki/Data_scraping");
        return PageData.builder()
                .url(url)
                .title(title + " - Wikipedia (Offline Mock)")
                .description("Offline mock description for " + title)
                .textContent("This is mock content for the page " + title + " since the crawler is running offline.")
                .discoveredLinks(mockLinks)
                .build();
    }
}
