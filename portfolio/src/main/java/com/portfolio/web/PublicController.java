package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.service.PublicContentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller
public class PublicController {
  private final PortfolioRepo portfolios; private final SectionRepo sections; private final ReportRepo reports; private final UserRepo users; private final PublicContentService content;
  @Value("${app.analytics.require-consent:true}") boolean requireConsent;
  public PublicController(PortfolioRepo p, SectionRepo s, ReportRepo r, UserRepo u, PublicContentService c) { portfolios = p; sections = s; reports = r; users = u; content = c; }
  private Portfolio published(String slug) { return portfolios.findBySlugAndPublishedTrue(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }

  @GetMapping("/") String home() { return "index"; }
  @GetMapping("/explore") String explore(Model m) { m.addAttribute("list", portfolios.findTop60ByPublishedTrueOrderByViewsDesc()); return "explore"; }

  @GetMapping("/portfolio/{slug}")
  String view(@PathVariable String slug, Model m) {
    Portfolio p = published(slug); p.views++; portfolios.save(p);
    m.addAttribute("p", p); java.util.List<Section> secs = sections.findByPortfolioIdOrderByPosition(p.id); m.addAttribute("sections", secs); m.addAttribute("preview", false); m.addAttribute("formTs", System.currentTimeMillis()); m.addAttribute("requireConsent", requireConsent);
    PortfolioContent pc = content.load(p); m.addAttribute("content", pc);
    return PortfolioViewBuilder.view(p, secs, pc, m);
  }
  /** Logged-in visitors can report a published portfolio; admins review it on /admin. */
  @PostMapping("/portfolio/{slug}/report")
  String report(@PathVariable String slug, @RequestParam String reason, @AuthenticationPrincipal User me, RedirectAttributes ra) {
    Portfolio p = published(slug); String r = reason.trim();
    if (r.length() < 5 || r.length() > 1000) { ra.addFlashAttribute("error", "Please describe the problem (5 to 1000 characters)."); return "redirect:/portfolio/" + p.slug; }
    Report rep = new Report(); rep.portfolio = p; rep.reporter = users.findById(me.id).orElseThrow(); rep.reason = r; reports.save(rep);
    ra.addFlashAttribute("msg", "Thank you. Our team will review this portfolio.");
    return "redirect:/portfolio/" + p.slug;
  }
}
