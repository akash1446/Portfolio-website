package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name = "contact_messages", indexes = @Index(name = "idx_cm_portfolio_time", columnList = "portfolio_id,created_at"))
public class ContactMessage {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @Column(nullable = false, length = 80) public String name;
  @Column(nullable = false, length = 120) public String email;
  @Column(nullable = false, length = 2000) public String message;
  @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) public MessageStatus status = MessageStatus.UNREAD;
  @Column(name = "created_at", nullable = false) public Instant createdAt = Instant.now();
}
