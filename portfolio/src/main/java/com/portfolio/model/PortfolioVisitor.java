package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
/** One row per anonymous visitor id and portfolio. The id is a random value made in the browser; no IP address or name is stored. */
@Entity @Table(name = "portfolio_visitors", uniqueConstraints = @UniqueConstraint(name = "uq_visitor", columnNames = {"portfolio_id", "visitor_id"}))
public class PortfolioVisitor {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Column(name = "visitor_id", nullable = false, length = 64) public String visitorId;
  @Column(name = "first_seen", nullable = false) public Instant firstSeen;
  @Column(name = "last_seen", nullable = false) public Instant lastSeen;
}
