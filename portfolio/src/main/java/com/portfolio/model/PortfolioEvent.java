package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
/** Section views, link clicks, resume downloads and contact-form attempts. Never contains message text. */
@Entity @Table(name = "portfolio_events", indexes = @Index(name = "idx_ev_portfolio_time", columnList = "portfolio_id,created_at"))
public class PortfolioEvent {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Column(name = "visitor_id", length = 64) public String visitorId;
  @Column(name = "session_id", length = 64) public String sessionId;
  @Enumerated(EnumType.STRING) @Column(name = "event_type", nullable = false, length = 30) public EventType eventType;
  @Column(length = 40) public String label;
  @Column(name = "created_at", nullable = false) public Instant createdAt = Instant.now();
}
