package com.crawler.web_crawler.service;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Service
public class PlaywrightService {

    private Playwright playwright;
    private Browser browser;

    @PostConstruct
    public void init() {
        System.out.println("🌐 Initializing Headless Playwright Browser Context...");
        try {
            playwright = Playwright.create();
            browser = playwright.chromium().launch(new com.microsoft.playwright.BrowserType.LaunchOptions()
                    .setHeadless(true));
            System.out.println("🌐 Headless Playwright Browser launched successfully!");
        } catch (Exception e) {
            System.err.println("❌ Failed to initialize Playwright: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public String fetchPageHtml(String url) {
        if (browser == null) {
            throw new IllegalStateException("Playwright Browser is not initialized");
        }
        
        // Spawn a lightweight, thread-safe BrowserContext
        try (BrowserContext context = browser.newContext()) {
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
    }

    @PreDestroy
    public void cleanup() {
        System.out.println("🌐 Closing Playwright Headless Browser resources...");
        try {
            if (browser != null) {
                browser.close();
            }
            if (playwright != null) {
                playwright.close();
            }
            System.out.println("🌐 Playwright closed successfully.");
        } catch (Exception e) {
            System.err.println("⚠️ Error during Playwright cleanup: " + e.getMessage());
        }
    }
}
