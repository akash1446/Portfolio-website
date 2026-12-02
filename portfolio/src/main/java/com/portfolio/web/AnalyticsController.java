package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.service.AnalyticsService;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriUtils;
/** Private to the portfolio owner. Everything is resolved from the logged-in user's own portfolio; no portfolio id is accepted from the client. */
@Controller
public class AnalyticsController {
  public static class Row {
    public final Long id; public final String name, email, message, status, sentAt, replyHref;
    Row(Long id, String name, String email, String message, String status, String sentAt, String replyHref) { this.id = id; this.name = name; this.email = email; this.message = message; this.status = status; this.sentAt = sentAt; this.replyHref = replyHref; }
  }
  private final PortfolioRepo portfolios; private final ContactMessageRepo messages; private final AnalyticsService analytics;
  private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm").withZone(ZoneId.systemDefault());
  public AnalyticsController(PortfolioRepo p, ContactMessageRepo m, AnalyticsService a) { portfolios = p; messages = m; analytics = a; }
  private Portfolio mine(User me) { return portfolios.findByOwnerId(me.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)); }

  @GetMapping("/dashboard/analytics") String page(@AuthenticationPrincipal User me, Model m) { m.addAttribute("p", mine(me)); return "analytics"; }

  @GetMapping("/api/analytics") @ResponseBody
  ResponseEntity<Map<String, Object>> api(@AuthenticationPrincipal User me, @RequestParam(defaultValue = "7d") String preset,
                                          @RequestParam(required = false) String from, @RequestParam(required = false) String to) {
    LocalDate today = analytics.today(), a, b = today;
    switch (preset) {
      case "today" -> a = today;
      case "30d" -> a = today.minusDays(29);
      case "90d" -> a = today.minusDays(89);
      case "custom" -> {
        try { a = LocalDate.parse(from); b = LocalDate.parse(to); } catch (RuntimeException e) { return bad("Choose a valid start and end date."); }
        if (b.isBefore(a)) return bad("The end date must not be before the start date.");
        if (ChronoUnit.DAYS.between(a, b) >= 366) return bad("Choose a range of at most 366 days.");
      }
      default -> a = today.minusDays(6);
    }
    return ResponseEntity.ok(analytics.report(mine(me).id, a, b));
  }
  private ResponseEntity<Map<String, Object>> bad(String msg) { return ResponseEntity.badRequest().body(Map.of("error", msg)); }

  private List<Row> rows(Long pid) {
    List<Row> out = new ArrayList<>();
    for (ContactMessage c : messages.findByPortfolioIdOrderByIdDesc(pid)) {
      String href = "mailto:" + c.email + "?subject=" + UriUtils.encodeQueryParam("Re: your message", StandardCharsets.UTF_8)
          + "&body=" + UriUtils.encodeQueryParam("Hi " + c.name + ",\n\n", StandardCharsets.UTF_8);
      out.add(new Row(c.id, c.name, c.email, c.message, c.status.name(), fmt.format(c.createdAt), href));
    }
    return out;
  }
  @GetMapping("/api/messages") @ResponseBody List<Row> list(@AuthenticationPrincipal User me) { return rows(mine(me).id); }

  @GetMapping("/dashboard/messages") String inbox(@AuthenticationPrincipal User me, Model m) {
    Portfolio p = mine(me); m.addAttribute("rows", rows(p.id)); m.addAttribute("unread", messages.countByPortfolioIdAndStatus(p.id, MessageStatus.UNREAD)); return "messages";
  }
  @PostMapping("/dashboard/messages/{id}/status")
  String status(@AuthenticationPrincipal User me, @PathVariable Long id, @RequestParam String status, RedirectAttributes ra) {
    ContactMessage c = messages.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    try { c.status = MessageStatus.valueOf(status); } catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }
    messages.save(c); return "redirect:/dashboard/messages";
  }
}
