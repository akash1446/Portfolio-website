package com.portfolio.repo;
import org.springframework.data.domain.Pageable;
import com.portfolio.model.PortfolioPageView;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface PageViewRepo extends JpaRepository<PortfolioPageView, Long> {
  @Query("select v.viewedAt, v.visitorId, v.sessionId, v.durationSeconds from PortfolioPageView v where v.portfolio.id = :pid and v.viewedAt >= :start and v.viewedAt < :end")
  List<Object[]> window(@Param("pid") Long pid, @Param("start") Instant start, @Param("end") Instant end);
  @Query("select count(distinct v.visitorId) from PortfolioPageView v where v.portfolio.id = :pid and v.viewedAt >= :start and v.viewedAt < :end")
  long uniqueVisitors(@Param("pid") Long pid, @Param("start") Instant start, @Param("end") Instant end);
  Optional<PortfolioPageView> findByIdAndVisitorIdAndSessionId(Long id, String visitorId, String sessionId);
  long countByPortfolioId(Long portfolioId);
  List<PortfolioPageView> findTop12ByPortfolioIdOrderByIdDesc(Long portfolioId);
  @Query("select count(v) from PortfolioPageView v where v.portfolio.id = :pid and v.viewedAt >= :start and v.viewedAt < :end")
  long countInWindow(@Param("pid") Long pid, @Param("start") Instant start, @Param("end") Instant end);
  /** Visitors that opened the portfolio in more than one session (all time). */
  @Query("select v.visitorId from PortfolioPageView v where v.portfolio.id = :pid group by v.visitorId having count(distinct v.sessionId) > 1")
  List<String> returningVisitorIds(@Param("pid") Long pid);
  /** [visitorId, page views, visits (sessions), average seconds on page] for the given anonymous visitor ids. */
  @Query("select v.visitorId, count(v), count(distinct v.sessionId), avg(v.durationSeconds) from PortfolioPageView v where v.portfolio.id = :pid and v.visitorId in :ids group by v.visitorId")
  List<Object[]> statsFor(@Param("pid") Long pid, @Param("ids") Collection<String> ids);
}
