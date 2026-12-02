package com.portfolio.repo;
import com.portfolio.model.Skill;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SkillRepo extends JpaRepository<Skill, Long> {
  List<Skill> findByPortfolioIdOrderByCategoryAscIdAsc(Long portfolioId);
  Optional<Skill> findByIdAndPortfolioOwnerId(Long id, Long ownerId);
  long countByPortfolioId(Long portfolioId);
}
