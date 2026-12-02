package com.portfolio.model;
import jakarta.persistence.*;
@Entity @Table(name = "portfolios", indexes = @Index(columnList = "slug"))
public class Portfolio {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_id", unique = true) public User owner;
  @Column(nullable = false, unique = true) public String slug;
  public String title, headline, photoUrl, resumeUrl, contactEmail, linkedinUrl, githubUrl;
  @Column(length = 4000) public String summary;
  public String template = "macos";
  public boolean published = false;
  public long views = 0;
}
