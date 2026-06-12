# 🕷️ Distributed Web Crawler & Search Engine

A high-performance distributed web crawler and full-text search engine built with **Spring Boot**, **Apache Kafka**, **Redis**, **PostgreSQL**, and **Microsoft Playwright**.

## 🏗️ Architecture

- **search-service**: Coordinates seeds, hosts the REST API, and queries crawled documents.
- **crawler-service**: Headless worker microservice that parses static pages (Jsoup) or dynamic JavaScript-rendered pages (Playwright) concurrently using virtual threads.
- **shared**: Shared library module containing JPA models and configuration.

## 🚀 Features

- **Hybrid Crawling**: Static fast-path fallbacks (Jsoup) + headless browser rendering (Playwright) with image/style request blocking.
- **Priority Queueing**: Targets with `.edu` or `.gov` domains route to `url-queue-high` priority topic; others to standard `url-queue`.
- **Resilient Retry & DLQ**: Auto-retries transient failures (3x with 1s backoff) before routing to Dead Letter Topics (`-dlt`). Bypasses retries for permanent errors (e.g. 404, Robots.txt forbidden) to route immediately.
- **Politeness & Rate-Limiting**: Strictly respects `robots.txt` and implements domain rate limits in Redis.
- **Bloom Filter Deduplication**: Atomic visited check in Redis to skip duplicated URLs.
- **Full-Text Search**: Powered by native PostgreSQL GIN index mapping.

## 🛠️ Getting Started

### 1. Launch Backing Services
```bash
docker-compose up -d
```

### 2. Build Modules
```bash
.\mvnw.cmd clean install -DskipTests
```

### 3. Run Services
Start both services in separate terminals:
```bash
.\mvnw.cmd -pl search-service spring-boot:run
.\mvnw.cmd -pl crawler-service spring-boot:run
```

---

## 🔌 API Examples

- **Seed URL**: `GET http://localhost:8081/seed?url=https://react.dev`
- **Search Engine**: `GET http://localhost:8081/search?q=react`
