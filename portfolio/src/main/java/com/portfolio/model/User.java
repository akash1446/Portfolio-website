package com.portfolio.model;
import jakarta.persistence.*;

@Entity @Table(name = "users")
public class User {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;

  @Column(nullable = false)
  public String name;

  @Column(nullable = false, unique = true)
  public String email;

  @Column(nullable = false)
  public String passwordHash;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  public Role role = Role.USER;

  /** Google account id (the stable "sub" claim). Null for accounts created before Google login. */
  @Column(unique = true)
  public String googleSub;

  public boolean enabled = true;
}
