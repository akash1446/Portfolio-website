package com.portfolio.model;
import jakarta.persistence.*;
import java.time.LocalDate;
@Entity @Table(name = "pf_experiences", indexes = @Index(name = "idx_exp_portfolio", columnList = "portfolio_id"))
public class Experience {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Column(nullable = false, length = 120) public String company;
  @Column(nullable = false, length = 120) public String role;
  @Column(name = "start_date", nullable = false) public LocalDate startDate;
  @Column(name = "end_date") public LocalDate endDate;
  @Column(name = "is_current", nullable = false) public boolean current = false;
  @Column(length = 2000) public String description;
}
