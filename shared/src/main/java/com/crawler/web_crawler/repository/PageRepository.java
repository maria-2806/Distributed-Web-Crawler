package com.crawler.web_crawler.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.crawler.web_crawler.entity.PageEntity;
import java.util.List;

@Repository
public interface PageRepository extends JpaRepository<PageEntity, Long> {
    
    boolean existsByUrl(String url);
    
    java.util.Optional<PageEntity> findByUrl(String url);

    // High-performance Native Full-Text Search lookup using the GIN index
    @Query(value = "SELECT * FROM pages WHERE to_tsvector('english', coalesce(title, '') || ' ' || coalesce(content, '')) @@ to_tsquery('english', :searchQuery)", nativeQuery = true)
    List<PageEntity> searchFullText(@Param("searchQuery") String searchQuery);
}
