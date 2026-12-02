package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@RestController
public class ApiController {
  public record SectionDto(String type, String heading, String body) {}
  public record PortfolioDto(String slug, String title, String headline, String summary, String template, boolean published, List<SectionDto> sections) {}
  private final PortfolioRepo portfolios; private final SectionRepo sections;
  public ApiController(PortfolioRepo p, SectionRepo s) { portfolios = p; sections = s; }
  private PortfolioDto dto(Portfolio p) {
    return new PortfolioDto(p.slug, p.title, p.headline, p.summary, p.template, p.published,
        sections.findByPortfolioIdOrderByPosition(p.id).stream().map(s -> new SectionDto(s.type.name(), s.heading, s.body)).toList());
  }
  /** Authenticated: returns only the caller's own portfolio. */
  @GetMapping("/api/portfolios/mine") PortfolioDto mine(@AuthenticationPrincipal User me) {
    return dto(portfolios.findByOwnerId(me.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
  }
  /** Public: published portfolios only; unpublished returns 404. */
  @GetMapping("/api/public/portfolios/{slug}") PortfolioDto pub(@PathVariable String slug) {
    return dto(portfolios.findBySlugAndPublishedTrue(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
  }
}
