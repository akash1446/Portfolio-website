package com.portfolio.repo;
import com.portfolio.model.Experience;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ExperienceRepo extends JpaRepository<Experience, Long> {
  List<Experience> findByPortfolioIdOrderByStartDateDescIdDesc(Long portfolioId);
  Optional<Experience> findByIdAndPortfolioOwnerId(Long id, Long ownerId);
  long countByPortfolioId(Long portfolioId);
}
