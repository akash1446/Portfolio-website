package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
@Controller @RequestMapping("/admin")
public class AdminController {
  private final UserRepo users; private final PortfolioRepo portfolios; private final ReportRepo reports;
  public AdminController(UserRepo u, PortfolioRepo p, ReportRepo r) { users = u; portfolios = p; reports = r; }
  @GetMapping String home(Model m) {
    m.addAttribute("totalUsers", users.count()); m.addAttribute("published", portfolios.countByPublished(true)); m.addAttribute("unpublished", portfolios.countByPublished(false));
    m.addAttribute("users", users.findAll()); m.addAttribute("reports", reports.findAllByOrderByIdDesc()); m.addAttribute("openReports", reports.countByStatus(ReportStatus.OPEN));
    return "admin";
  }
  @PostMapping("/users/{id}/toggle") String toggle(@AuthenticationPrincipal User me, @PathVariable Long id) {
    users.findById(id).filter(u -> !u.id.equals(me.id) && u.role != Role.ADMIN).ifPresent(u -> { u.enabled = !u.enabled; users.save(u); });
    return "redirect:/admin";
  }
  @PostMapping("/reports/{id}/dismiss") String dismiss(@PathVariable Long id) {
    Report r = reports.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); r.status = ReportStatus.DISMISSED; reports.save(r); return "redirect:/admin#reports";
  }
  @PostMapping("/reports/{id}/unpublish") String unpublish(@PathVariable Long id) {
    Report r = reports.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    Portfolio p = r.portfolio; p.published = false; portfolios.save(p); r.status = ReportStatus.ACTIONED; reports.save(r); return "redirect:/admin#reports";
  }
}
