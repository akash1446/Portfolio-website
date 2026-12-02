package com.portfolio.repo;
import org.springframework.data.domain.Pageable;
import com.portfolio.model.PortfolioVisitor;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface PortfolioVisitorRepo extends JpaRepository<PortfolioVisitor, Long> {
  Optional<PortfolioVisitor> findByPortfolioIdAndVisitorId(Long portfolioId, String visitorId);
  @Query("select v.visitorId from PortfolioVisitor v where v.portfolio.id = :pid and v.firstSeen < :before and v.visitorId in :ids")
  List<String> seenBefore(@Param("pid") Long pid, @Param("before") Instant before, @Param("ids") Collection<String> ids);
  long countByPortfolioId(Long portfolioId);
  @Query("select v from PortfolioVisitor v where v.portfolio.id = :pid order by v.lastSeen desc")
  List<PortfolioVisitor> recent(@Param("pid") Long pid, Pageable page);
}
