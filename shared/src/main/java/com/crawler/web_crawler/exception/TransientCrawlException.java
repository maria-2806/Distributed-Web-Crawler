package com.crawler.web_crawler.exception;

public class TransientCrawlException extends CrawlException {
    public TransientCrawlException(String message) {
        super(message);
    }

    public TransientCrawlException(String message, Throwable cause) {
        super(message, cause);
    }
}
