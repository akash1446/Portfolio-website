package com.portfolio.repo;
import com.portfolio.model.Education;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EducationRepo extends JpaRepository<Education, Long> {
  List<Education> findByPortfolioIdOrderByStartYearDescIdDesc(Long portfolioId);
  Optional<Education> findByIdAndPortfolioOwnerId(Long id, Long ownerId);   // ownership enforced in the query
  long countByPortfolioId(Long portfolioId);
}
