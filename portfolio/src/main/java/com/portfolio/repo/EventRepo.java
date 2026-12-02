package com.portfolio.repo;
import com.portfolio.model.EventType;
import com.portfolio.model.PortfolioEvent;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface EventRepo extends JpaRepository<PortfolioEvent, Long> {
  @Query("select e.createdAt, e.eventType, e.label from PortfolioEvent e where e.portfolio.id = :pid and e.createdAt >= :start and e.createdAt < :end")
  List<Object[]> window(@Param("pid") Long pid, @Param("start") Instant start, @Param("end") Instant end);
  long countByPortfolioIdAndEventType(Long portfolioId, EventType type);
  List<PortfolioEvent> findTop12ByPortfolioIdOrderByIdDesc(Long portfolioId);
}
