package com.portfolio.service;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
/** Creates an admin / demo users only when the matching environment variables are provided. No credentials live in the code. */
@Component
public class Seeder implements CommandLineRunner {
  private final UserRepo users; private final SectionRepo sections; private final PortfolioRepo portfolios; private final PortfolioService ps; private final PasswordEncoder enc;
  @Value("${app.admin.email:}") String adminEmail; @Value("${app.admin.password:}") String adminPass;
  @Value("${app.seed-demo:false}") boolean demo; @Value("${app.demo.password:}") String demoPass;
  public Seeder(UserRepo u, SectionRepo s, PortfolioRepo p, PortfolioService ps, PasswordEncoder e) { users = u; sections = s; portfolios = p; this.ps = ps; enc = e; }
  @Override public void run(String... args) {
    if (!adminEmail.isBlank() && !users.existsByEmailIgnoreCase(adminEmail)) ps.createFor(make("Admin", adminEmail, adminPass.length() >= 8 ? adminPass : java.util.UUID.randomUUID() + "Aa1", Role.ADMIN));   // signs in with Google; the password is never used
    if (demo && demoPass.length() >= 8) for (String[] d : new String[][]{{"Asha Rao", "asha@example.com"}, {"Ravi Kumar", "ravi@example.com"}}) {
      if (users.existsByEmailIgnoreCase(d[1])) continue;
      User u = make(d[0], d[1], demoPass, Role.USER); Portfolio p = ps.createFor(u);
      p.headline = "Full-stack developer"; p.summary = "Sample portfolio created by the demo seeder."; p.published = true; portfolios.save(p);
      add(p, SectionType.SKILLS, "Skills", "Java, Spring Boot, PostgreSQL, Thymeleaf", 0);
      add(p, SectionType.PROJECTS, "Projects", "Folio - portfolio builder\nTask tracker API", 1);
    }
  }
  private User make(String n, String e, String pw, Role role) { User u = new User(); u.name = n; u.email = e.toLowerCase(); u.passwordHash = enc.encode(pw); u.role = role; return users.save(u); }
  private void add(Portfolio p, SectionType t, String h, String b, int pos) { Section s = new Section(); s.portfolio = p; s.type = t; s.heading = h; s.body = b; s.position = pos; sections.save(s); }
}
