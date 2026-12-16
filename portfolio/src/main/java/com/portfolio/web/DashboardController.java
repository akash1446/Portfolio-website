package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.service.AiService;
import com.portfolio.service.PortfolioService;
import com.portfolio.service.PublicContentService;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
/** Every handler resolves data from the authenticated user's id (taken from the JWT). No owner id from the client is ever trusted. */
@Controller @RequestMapping("/dashboard")
public class DashboardController {
  public static final List<String> TEMPLATES = List.of("modern", "minimal", "macos", "glass", "creative", "corporate", "futuristic", "editorial", "developer", "elegant");
  private final PortfolioRepo portfolios; private final SectionRepo sections; private final UserRepo users; private final PasswordEncoder enc; private final AiService ai; private final PublicContentService content;
  public DashboardController(PortfolioRepo p, SectionRepo s, UserRepo u, PasswordEncoder e, AiService a, PublicContentService c) { portfolios = p; sections = s; users = u; enc = e; ai = a; content = c; }
  private Portfolio mine(User me) { return portfolios.findByOwnerId(me.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
  private Section mySection(Long id, User me) { return sections.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
  private static boolean has(String s) { return s != null && !s.isBlank(); }
  private static boolean strong(String pw) { return pw.length() >= 8 && pw.matches(".*[A-Za-z].*") && pw.matches(".*\\d.*"); }

  @GetMapping String home(@AuthenticationPrincipal User me, Model m) {
    Portfolio p = mine(me); List<Section> secs = sections.findByPortfolioIdOrderByPosition(p.id);
    int pts = (has(p.headline) ? 1 : 0) + (has(p.summary) ? 1 : 0) + (has(p.photoUrl) ? 1 : 0) + (has(p.resumeUrl) ? 1 : 0)
        + Math.min(6, (int) secs.stream().map(s -> s.type).distinct().count());
    m.addAttribute("me", me); m.addAttribute("p", p); m.addAttribute("sections", secs); m.addAttribute("completion", pts * 10);
    m.addAttribute("types", SectionType.values()); m.addAttribute("templates", TEMPLATES);
    return "dashboard";
  }
  @GetMapping("/preview") String preview(@AuthenticationPrincipal User me, Model m) {
    Portfolio p = mine(me); List<Section> secs = sections.findByPortfolioIdOrderByPosition(p.id); m.addAttribute("p", p); m.addAttribute("sections", secs); m.addAttribute("preview", true); PortfolioContent pc = content.load(p); m.addAttribute("content", pc); return PortfolioViewBuilder.view(p, secs, pc, m);
  }
  @PostMapping("/profile")
  String profile(@AuthenticationPrincipal User me, @RequestParam String slug, @RequestParam String title, @RequestParam(required = false) String headline,
                 @RequestParam(required = false) String summary, @RequestParam(required = false) String photoUrl, @RequestParam(required = false) String resumeUrl, @RequestParam(required = false) String contactEmail, @RequestParam(required = false) String linkedinUrl, @RequestParam(required = false) String githubUrl,
                 @RequestParam String template, RedirectAttributes ra) {
    Portfolio p = mine(me); String s = PortfolioService.slugify(slug);
    if (portfolios.existsBySlugAndIdNot(s, p.id)) { ra.addFlashAttribute("error", "That portfolio address is taken. Try another."); return "redirect:/dashboard"; }
    if (!TEMPLATES.contains(template)) template = "macos";
    if (has(contactEmail) && !contactEmail.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) { ra.addFlashAttribute("error", "Enter a valid public contact email."); return "redirect:/dashboard"; }
    for (String u : new String[]{photoUrl, resumeUrl, linkedinUrl, githubUrl}) if (has(u) && !u.matches("^https://\\S+$")) { ra.addFlashAttribute("error", "Photo, resume, LinkedIn and GitHub links must start with https://"); return "redirect:/dashboard"; }
    p.slug = s; p.title = title.trim(); p.headline = headline; p.summary = summary; p.photoUrl = has(photoUrl) ? photoUrl : null; p.resumeUrl = has(resumeUrl) ? resumeUrl : null; p.contactEmail = has(contactEmail) ? contactEmail.trim() : null; p.linkedinUrl = has(linkedinUrl) ? linkedinUrl.trim() : null; p.githubUrl = has(githubUrl) ? githubUrl.trim() : null; p.template = template;
    portfolios.save(p); ra.addFlashAttribute("msg", "Profile saved."); return "redirect:/dashboard";
  }
  @PostMapping("/ai/summary")
  String aiSummary(@AuthenticationPrincipal User me, @RequestParam String points, RedirectAttributes ra) {
    ra.addFlashAttribute("points", points);
    try {
      ra.addFlashAttribute("draftSummary", ai.summary(me.id, points));
      ra.addFlashAttribute("msg", "Draft ready in the summary box below. Edit it, then click Save profile.");
    } catch (IllegalArgumentException | IllegalStateException e) { ra.addFlashAttribute("error", e.getMessage()); }
    return "redirect:/dashboard#profile";
  }
  @PostMapping("/publish") String publish(@AuthenticationPrincipal User me, RedirectAttributes ra) {
    Portfolio p = mine(me); p.published = !p.published; portfolios.save(p);
    ra.addFlashAttribute("msg", p.published ? "Published." : "Unpublished."); return "redirect:/dashboard";
  }
  @PostMapping("/sections") String add(@AuthenticationPrincipal User me, @RequestParam SectionType type, @RequestParam String heading, @RequestParam String body, RedirectAttributes ra) {
    Portfolio p = mine(me); Section s = new Section(); s.portfolio = p; s.type = type; s.heading = heading.trim(); s.body = body; s.position = sections.findByPortfolioIdOrderByPosition(p.id).size();
    sections.save(s); ra.addFlashAttribute("msg", "Section added."); return "redirect:/dashboard#sections";
  }
  @PostMapping("/sections/{id}") String edit(@AuthenticationPrincipal User me, @PathVariable Long id, @RequestParam SectionType type, @RequestParam String heading, @RequestParam String body, RedirectAttributes ra) {
    Section s = mySection(id, me); s.type = type; s.heading = heading.trim(); s.body = body; sections.save(s); ra.addFlashAttribute("msg", "Section saved."); return "redirect:/dashboard#sections";
  }
  @PostMapping("/sections/{id}/delete") String delete(@AuthenticationPrincipal User me, @PathVariable Long id, RedirectAttributes ra) {
    sections.delete(mySection(id, me)); ra.addFlashAttribute("msg", "Section deleted."); return "redirect:/dashboard#sections";
  }
  @PostMapping("/sections/{id}/move") String move(@AuthenticationPrincipal User me, @PathVariable Long id, @RequestParam String dir) {
    mySection(id, me); List<Section> all = new ArrayList<>(sections.findByPortfolioIdOrderByPosition(mine(me).id));
    int i = -1; for (int k = 0; k < all.size(); k++) if (all.get(k).id.equals(id)) i = k;
    int j = "up".equals(dir) ? i - 1 : i + 1;
    if (i >= 0 && j >= 0 && j < all.size()) Collections.swap(all, i, j);
    for (int k = 0; k < all.size(); k++) all.get(k).position = k;
    sections.saveAll(all); return "redirect:/dashboard#sections";
  }
  @PostMapping("/account") String account(@AuthenticationPrincipal User me, @RequestParam String name, @RequestParam(required = false) String currentPassword,
                                          @RequestParam(required = false) String newPassword, RedirectAttributes ra) {
    User u = users.findById(me.id).orElseThrow();
    if (name.trim().length() >= 2) u.name = name.trim();
    if (has(newPassword)) {
      if (!has(currentPassword) || !enc.matches(currentPassword, u.passwordHash)) { ra.addFlashAttribute("error", "Current password is incorrect."); return "redirect:/account"; }
      if (!strong(newPassword)) { ra.addFlashAttribute("error", "New password needs 8+ characters with a letter and a number."); return "redirect:/account"; }
      u.passwordHash = enc.encode(newPassword);
    }
    users.save(u); ra.addFlashAttribute("msg", "Account updated."); return "redirect:/account";
  }
}
