package com.portfolio.repo;
import com.portfolio.model.Section;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SectionRepo extends JpaRepository<Section, Long> {
  List<Section> findByPortfolioIdOrderByPosition(Long portfolioId);
  Optional<Section> findByIdAndPortfolioOwnerId(Long id, Long ownerId);   // ownership enforced in the query
}
