package com.portfolio.repo;
import org.springframework.data.domain.Pageable;
import com.portfolio.model.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ContactMessageRepo extends JpaRepository<ContactMessage, Long> {
  List<ContactMessage> findByPortfolioIdOrderByIdDesc(Long portfolioId);
  Optional<ContactMessage> findByIdAndPortfolioOwnerId(Long id, Long ownerId);   // ownership enforced in the query
  long countByPortfolioIdAndStatus(Long portfolioId, MessageStatus status);
  long countByPortfolioId(Long portfolioId);
  List<ContactMessage> findTop5ByPortfolioIdOrderByIdDesc(Long portfolioId);
}
