package com.portfolio.web.admin;
import com.portfolio.model.*;
import com.portfolio.service.AdminContentService;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
/** The admin console pages. Each page is an HTML shell; the data comes from /api/admin/** and /api/analytics. Only a signed-in owner reaches these routes. */
@Controller
public class ConsolePageController {
  private static final Map<String, String> TITLES = Map.of("overview", "Dashboard Overview", "analytics", "Analytics", "education", "Education", "resume", "Resume Management",
      "profile-views", "Profile Views", "projects", "Projects Management", "skills", "Skills Management", "experience", "Experience Management", "messages", "Messages", "settings", "Settings");
  private final AdminContentService content;
  public ConsolePageController(AdminContentService c) { content = c; }
  private String page(String key, User me, Model m) {
    Portfolio p = content.portfolio(me);
    m.addAttribute("page", key); m.addAttribute("title", TITLES.get(key)); m.addAttribute("me", me); m.addAttribute("p", p);
    return "console/" + key;
  }
  @GetMapping("/console") String overview(@AuthenticationPrincipal User me, Model m) { return page("overview", me, m); }
  @GetMapping("/console/analytics") String analytics(@AuthenticationPrincipal User me, Model m) { return page("analytics", me, m); }
  @GetMapping("/console/education") String education(@AuthenticationPrincipal User me, Model m) { return page("education", me, m); }
  @GetMapping("/console/resume") String resume(@AuthenticationPrincipal User me, Model m) { return page("resume", me, m); }
  @GetMapping("/console/profile-views") String profileViews(@AuthenticationPrincipal User me, Model m) { return page("profile-views", me, m); }
  @GetMapping("/console/projects") String projects(@AuthenticationPrincipal User me, Model m) { return page("projects", me, m); }
  @GetMapping("/console/skills") String skills(@AuthenticationPrincipal User me, Model m) { return page("skills", me, m); }
  @GetMapping("/console/experience") String experience(@AuthenticationPrincipal User me, Model m) { return page("experience", me, m); }
  @GetMapping("/console/messages") String messages(@AuthenticationPrincipal User me, Model m) { return page("messages", me, m); }
  @GetMapping("/console/settings") String settings(@AuthenticationPrincipal User me, Model m) { return page("settings", me, m); }
}
