package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "reports", indexes = @Index(columnList = "status"))
public class Report {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @ManyToOne(optional = false) @JoinColumn(name = "reporter_id") public User reporter;
  @Column(length = 1000, nullable = false) public String reason;
  @Enumerated(EnumType.STRING) @Column(nullable = false) public ReportStatus status = ReportStatus.OPEN;
  public Instant createdAt = Instant.now();
}
