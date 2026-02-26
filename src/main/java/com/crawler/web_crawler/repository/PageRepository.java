package com.crawler.web_crawler.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.crawler.web_crawler.entity.PageEntity;

@Repository
public interface PageRepository extends JpaRepository<PageEntity, Long> {
    // This interface gives us save(), findById(), etc. for free!
    boolean existsByUrl(String url);
}