package com.portfolio.repo;
import com.portfolio.model.Portfolio;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PortfolioRepo extends JpaRepository<Portfolio, Long> {
  Optional<Portfolio> findByOwnerId(Long ownerId);
  Optional<Portfolio> findBySlugAndPublishedTrue(String slug);
  boolean existsBySlug(String slug);
  boolean existsBySlugAndOwnerId(String slug, Long ownerId);
  boolean existsBySlugAndIdNot(String slug, Long id);
  java.util.List<Portfolio> findTop60ByPublishedTrueOrderByViewsDesc();
  long countByPublished(boolean published);
}
