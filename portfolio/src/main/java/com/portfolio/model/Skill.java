package com.portfolio.model;
import jakarta.persistence.*;
/** A single skill. Skills with the same category are grouped together on the public portfolio. level is 1 (beginner) to 5 (expert). */
@Entity @Table(name = "pf_skills", indexes = @Index(name = "idx_skill_portfolio", columnList = "portfolio_id"))
public class Skill {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Column(nullable = false, length = 60) public String name;
  @Column(nullable = false, length = 60) public String category;
  @Column(nullable = false) public int level = 3;
}
