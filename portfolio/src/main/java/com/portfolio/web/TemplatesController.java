package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.PortfolioRepo;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller @RequestMapping("/templates")
public class TemplatesController {
  static final List<String[]> LIST = List.of(
    new String[]{"modern", "Modern Developer", "Monospace type, deep navy, sky-blue accents."},
    new String[]{"minimal", "Minimal", "White space, black text, no decoration."},
    new String[]{"macos", "Apple macOS", "Frosted glass window with traffic-light controls."},
    new String[]{"glass", "Dark Glassmorphism", "Purple gradient with strong glass blur."},
    new String[]{"creative", "Creative Designer", "Warm colours, serif headings, rounded cards."},
    new String[]{"corporate", "Corporate Professional", "Clean blue and grey, square corners."},
    new String[]{"futuristic", "Futuristic Developer", "Dark purple glow, animated particles, typing intro, stats and GitHub."},
    new String[]{"editorial", "Editorial Portfolio", "Elegant magazine layout, warm paper tones, refined serif typography."},
    new String[]{"developer", "Code Studio", "Dark developer workspace, terminal-inspired accents and crisp project cards."},
    new String[]{"elegant", "Elegant Professional", "Premium ivory and emerald palette with spacious, polished sections."},
    new String[]{"tech-startup", "Tech Startup", "Bold cobalt accents, product-style sections and a confident technology aesthetic."},
    new String[]{"photography", "Photography Studio", "Immersive dark gallery styling with large visual-first presentation."},
    new String[]{"student", "Student & Graduate", "Friendly, approachable layout for education, skills, projects and achievements."},
    new String[]{"food-bistro", "Bistro & Restaurant", "Warm terracotta, artisan food photography and an inviting restaurant look."},
    new String[]{"food-cafe", "Modern Café", "Fresh cream, espresso and sage colours with café and bakery photography."},
    new String[]{"food-chef", "Chef & Culinary", "Premium charcoal and gold presentation with chef and plated-dish photography."},
    new String[]{"food-portfolio", "Food Portfolio", "A vibrant editorial food showcase for food creators, reviewers and culinary brands."});
  private final PortfolioRepo portfolios;
  public TemplatesController(PortfolioRepo p) { portfolios = p; }
  private Portfolio mine(User me) { return portfolios.findByOwnerId(me.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }
  @GetMapping String page(@AuthenticationPrincipal User me, Model m) { m.addAttribute("list", LIST); m.addAttribute("current", mine(me).template); return "templates"; }
  @PostMapping("/select") String select(@AuthenticationPrincipal User me, @RequestParam String template, RedirectAttributes ra) {
    if (LIST.stream().noneMatch(t -> t[0].equals(template))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    Portfolio p = mine(me); p.template = template; portfolios.save(p); ra.addFlashAttribute("msg", "Template changed."); return "redirect:/templates";
  }
}
