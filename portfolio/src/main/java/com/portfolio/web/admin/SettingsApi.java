package com.portfolio.web.admin;
import com.portfolio.dto.AdminDtos.*;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.service.*;
import com.portfolio.web.DashboardController;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
/** Profile, public links, template, publish switch and account name. Same rules as the classic dashboard. */
@RestController @RequestMapping("/api/admin/settings")
public class SettingsApi {
  private final PortfolioRepo portfolios; private final UserRepo users; private final AdminContentService content;
  public SettingsApi(PortfolioRepo p, UserRepo u, AdminContentService c) { portfolios = p; users = u; content = c; }
  private static String nz(String s) { return s == null || s.isBlank() ? null : s.trim(); }
  private SettingsResponse dto(User u, Portfolio p) {
    return new SettingsResponse(u.email, u.role.name(), u.name, p.title, p.slug, p.headline, p.summary, p.photoUrl, p.resumeUrl, p.contactEmail, p.linkedinUrl, p.githubUrl, p.template, p.published, DashboardController.TEMPLATES);
  }
  @GetMapping SettingsResponse get(@AuthenticationPrincipal User me) { return dto(users.findById(me.id).orElseThrow(), content.portfolio(me)); }
  @PutMapping
  SettingsResponse save(@AuthenticationPrincipal User me, @Valid @RequestBody SettingsRequest r) {
    Portfolio p = content.portfolio(me); User u = users.findById(me.id).orElseThrow();
    String slug = PortfolioService.slugify(r.slug());
    if (portfolios.existsBySlugAndIdNot(slug, p.id)) throw new ResponseStatusException(HttpStatus.CONFLICT, "That portfolio address is taken. Try another.");
    if (!DashboardController.TEMPLATES.contains(r.template())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown template.");
    u.name = r.accountName().trim(); users.save(u);
    p.slug = slug; p.title = r.title().trim(); p.headline = nz(r.headline()); p.summary = nz(r.summary()); p.photoUrl = nz(r.photoUrl()); p.resumeUrl = nz(r.resumeUrl());
    p.contactEmail = nz(r.contactEmail()); p.linkedinUrl = nz(r.linkedinUrl()); p.githubUrl = nz(r.githubUrl()); p.template = r.template(); p.published = r.published();
    portfolios.save(p);
    return dto(u, p);
  }
}
