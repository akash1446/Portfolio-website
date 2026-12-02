package com.portfolio.service;
import com.portfolio.model.*;
import com.portfolio.repo.PortfolioRepo;
import org.springframework.stereotype.Service;
@Service
public class PortfolioService {
  private final PortfolioRepo repo;
  public PortfolioService(PortfolioRepo repo) { this.repo = repo; }
  public Portfolio createFor(User u) {
    Portfolio p = new Portfolio(); p.owner = u; p.slug = uniqueSlug(u.name); p.title = u.name; return repo.save(p);
  }
  public static String slugify(String n) {
    String s = n.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", ""); return s.isEmpty() ? "user" : s;
  }
  private String uniqueSlug(String name) {
    String base = slugify(name), s = base; int i = 2; while (repo.existsBySlug(s)) s = base + "-" + i++; return s;
  }
}
