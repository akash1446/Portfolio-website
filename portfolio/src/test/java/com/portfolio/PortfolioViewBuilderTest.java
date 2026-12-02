package com.portfolio;
import static org.junit.jupiter.api.Assertions.*;
import com.portfolio.model.*;
import com.portfolio.web.PortfolioViewBuilder;
import java.util.List;
import org.junit.jupiter.api.Test;
class PortfolioViewBuilderTest {
  private static Section sec(SectionType t, String h, String b) { Section s = new Section(); s.type = t; s.heading = h; s.body = b; return s; }
  private static PortfolioViewBuilder.View build(String headline, String github, Section... s) {
    Portfolio p = new Portfolio(); p.title = "Hasan"; p.headline = headline; p.githubUrl = github;
    return PortfolioViewBuilder.build(p, List.of(s));
  }
  @Test void skillsAreGroupedByCategoryAndHeadlineBecomesTypedWords() {
    var v = build("Java Developer | Backend Engineer", null, sec(SectionType.SKILLS, "Skills", "Backend: Java, Spring Boot\nTools: Git, Docker"));
    assertEquals(2, v.skills.size()); assertEquals(4, v.skillCount); assertEquals("Java Developer|Backend Engineer", v.typed);
  }
  @Test void genericProjectHeadingSplitsLinesAndSpecificHeadingKeepsOneCard() {
    var v = build("Dev", null, sec(SectionType.PROJECTS, "Projects", "Portfolio \u2013 Spring Boot app\nChat app - Node"), sec(SectionType.PROJECTS, "Food Ordering", "Cart\nPayments"));
    assertEquals(3, v.projectCount); assertEquals("Portfolio", v.projects.get(0).title); assertEquals("Food Ordering", v.projects.get(2).title); assertEquals(2, v.projects.get(2).points.size());
  }
  @Test void githubUsernameIsReadOnlyFromGithubLinks() {
    assertEquals("octocat", build("x", "https://github.com/octocat", sec(SectionType.ABOUT, "About", "Hi")).githubUser);
    assertNull(build("x", "https://evil.example/octocat").githubUser);
  }
}
