package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "portfolio_page_views", indexes = @Index(name = "idx_pv_portfolio_time", columnList = "portfolio_id,viewed_at"))
public class PortfolioPageView {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Column(name = "visitor_id", nullable = false, length = 64) public String visitorId;
  @Column(name = "session_id", nullable = false, length = 64) public String sessionId;
  @Column(name = "viewed_at", nullable = false) public Instant viewedAt;
  @Column(name = "duration_seconds") public Integer durationSeconds;
}
