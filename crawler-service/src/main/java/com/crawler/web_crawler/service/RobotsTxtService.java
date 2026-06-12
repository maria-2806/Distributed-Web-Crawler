package com.crawler.web_crawler.service;

import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.time.Duration;
import com.panforge.robotstxt.RobotsTxt;

@Service
public class RobotsTxtService {

    private final RedissonClient redissonClient;

    public RobotsTxtService(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    public boolean isAllowed(String urlString) {
        try {
            URI uri = new URI(urlString);
            String host = uri.getHost();
            String protocol = uri.getScheme();
            String path = uri.getPath() == null || uri.getPath().isEmpty() ? "/" : uri.getPath();
            
            String redisKey = "robots:" + host;
            RBucket<String> cachedRobots = redissonClient.getBucket(redisKey);

            String robotsContent;
            if (cachedRobots.isExists()) {
                robotsContent = cachedRobots.get();
            } else {
                // Fetch robots.txt from the target domain
                String robotsUrl = protocol + "://" + host + "/robots.txt";
                try (InputStream in = new URL(robotsUrl).openStream()) {
                    robotsContent = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    // Cache rules for 24 hours to reduce network overhead
                    cachedRobots.set(robotsContent, Duration.ofDays(1));
                } catch (Exception e) {
                    // If a site doesn't have a robots.txt, assume crawling is allowed
                    return true;
                }
            }

            // Parse the rules using our library
            RobotsTxt robotsTxt = RobotsTxt.read(new java.io.ByteArrayInputStream(robotsContent.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            // Check if our specific user-agent (or wildcard '*') is allowed to access the path
            return robotsTxt.query("MySimpleCrawler/1.0", path);

        } catch (Exception e) {
            System.err.println("⚠️ Error checking robots.txt for " + urlString + ": " + e.getMessage());
            return true; // Fallback to safe true on parsing failures
        }
    }
}
