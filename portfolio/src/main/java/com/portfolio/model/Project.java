package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "pf_projects", indexes = @Index(name = "idx_proj_portfolio", columnList = "portfolio_id"))
public class Project {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Column(nullable = false, length = 120) public String title;
  @Column(length = 2000) public String description;
  @Column(name = "tech_stack", length = 250) public String techStack;
  @Column(name = "live_url", length = 255) public String liveUrl;
  @Column(name = "repo_url", length = 255) public String repoUrl;
  @Column(name = "created_at", nullable = false) public Instant createdAt = Instant.now();
}
