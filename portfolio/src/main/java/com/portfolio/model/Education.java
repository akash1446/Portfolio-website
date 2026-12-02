package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
/** One education record owned by a portfolio. endYear = null means "Present". */
@Entity @Table(name = "pf_education", indexes = @Index(name = "idx_edu_portfolio", columnList = "portfolio_id"))
public class Education {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Column(nullable = false, length = 150) public String institution;
  @Column(nullable = false, length = 120) public String degree;
  @Column(length = 120) public String specialization;
  @Column(name = "start_year", nullable = false) public Integer startYear;
  @Column(name = "end_year") public Integer endYear;
  @Column(length = 60) public String grade;
  @Column(length = 2000) public String description;
  @Column(name = "created_at", nullable = false) public Instant createdAt = Instant.now();
}
