package com.crawler.web_crawler.exception;

public class PermanentCrawlException extends CrawlException {
    public PermanentCrawlException(String message) {
        super(message);
    }

    public PermanentCrawlException(String message, Throwable cause) {
        super(message, cause);
    }
}
