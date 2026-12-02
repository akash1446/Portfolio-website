package com.portfolio.repo;
import com.portfolio.model.Project;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProjectRepo extends JpaRepository<Project, Long> {
  List<Project> findByPortfolioIdOrderByIdAsc(Long portfolioId);
  Optional<Project> findByIdAndPortfolioOwnerId(Long id, Long ownerId);
  long countByPortfolioId(Long portfolioId);
}
