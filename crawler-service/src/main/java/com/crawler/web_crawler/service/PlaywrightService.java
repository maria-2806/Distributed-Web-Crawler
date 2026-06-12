package com.crawler.web_crawler.service;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Service
public class PlaywrightService {

    private final BlockingQueue<BrowserInstance> browserPool = new LinkedBlockingQueue<>();
    private int poolSize;

    @PostConstruct
    public void init() {
        // Automatically determine pool size based on CPU cores, keeping it safe (between 2 and 4)
        int cores = Runtime.getRuntime().availableProcessors();
        poolSize = Math.max(2, Math.min(4, cores / 2));
        
        System.out.println("🌐 Initializing Headless Playwright Browser Pool (Size: " + poolSize + ")...");
        for (int i = 0; i < poolSize; i++) {
            try {
                Playwright playwright = Playwright.create();
                Browser browser = playwright.chromium().launch(new com.microsoft.playwright.BrowserType.LaunchOptions()
                        .setHeadless(true));
                browserPool.add(new BrowserInstance(playwright, browser));
                System.out.println("🌐 Headless Playwright Browser Instance #" + (i + 1) + " launched successfully!");
            } catch (Exception e) {
                System.err.println("❌ Failed to initialize Playwright Instance #" + (i + 1) + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        if (browserPool.isEmpty()) {
            throw new IllegalStateException("Failed to initialize any Playwright Browser instances in the pool");
        }
    }

    public String fetchPageHtml(String url) {
        BrowserInstance instance = null;
        try {
            // Lease an instance from the pool
            instance = browserPool.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while waiting for a Playwright Browser instance", e);
        }

        try {
            // Spawn a lightweight BrowserContext on the leased Browser
            try (BrowserContext context = instance.browser().newContext()) {
                try (Page page = context.newPage()) {
                    // Abort unnecessary asset requests to optimize crawl speed and bandwidth
                    page.route("**/*", route -> {
                        String resourceType = route.request().resourceType();
                        if ("image".equals(resourceType) || "stylesheet".equals(resourceType) || "font".equals(resourceType) || "media".equals(resourceType)) {
                            route.abort();
                        } else {
                            route.resume();
                        }
                    });

                    // Navigate and wait for DOM elements to fully settle
                    page.navigate(url);
                    page.waitForLoadState(com.microsoft.playwright.options.LoadState.NETWORKIDLE);
                    
                    return page.content();
                }
            }
        } finally {
            // Put the instance back into the pool
            if (instance != null) {
                browserPool.add(instance);
            }
        }
    }

    @PreDestroy
    public void cleanup() {
        System.out.println("🌐 Closing Playwright Headless Browser Pool resources...");
        BrowserInstance instance;
        while ((instance = browserPool.poll()) != null) {
            try {
                instance.browser().close();
                instance.playwright().close();
            } catch (Exception e) {
                System.err.println("⚠️ Error during Playwright instance cleanup: " + e.getMessage());
            }
        }
        System.out.println("🌐 Playwright Browser Pool closed successfully.");
    }

    private record BrowserInstance(Playwright playwright, Browser browser) {}
}
