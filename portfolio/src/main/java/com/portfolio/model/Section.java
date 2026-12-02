package com.portfolio.model;
import jakarta.persistence.*;
@Entity @Table(name = "sections", indexes = @Index(columnList = "portfolio_id"))
public class Section {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Enumerated(EnumType.STRING) @Column(nullable = false) public SectionType type;
  public String heading;
  @Column(length = 4000) public String body;
  public int position;
}
