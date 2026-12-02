package com.portfolio.web.admin;
import com.portfolio.model.User;
import com.portfolio.service.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/admin")
public class StatsApi {
  private final AdminStatsService stats; private final AdminContentService content;
  public StatsApi(AdminStatsService s, AdminContentService c) { stats = s; content = c; }
  @GetMapping("/overview") Map<String, Object> overview(@AuthenticationPrincipal User me) { return stats.overview(content.portfolio(me)); }
  @GetMapping("/stats/series") Map<String, Object> series(@AuthenticationPrincipal User me) { return stats.series(content.portfolio(me)); }
  /** Cards, visitor history and date-wise statistics. Range defaults to the last 30 days (at most 366 days). */
  @GetMapping("/profile-views")
  Map<String, Object> profileViews(@AuthenticationPrincipal User me, @RequestParam(required = false) String from, @RequestParam(required = false) String to) {
    LocalDate b = stats.today(), a = b.minusDays(29);
    try { if (from != null && !from.isBlank()) a = LocalDate.parse(from); if (to != null && !to.isBlank()) b = LocalDate.parse(to); }
    catch (RuntimeException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid start and end date."); }
    if (b.isBefore(a)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The end date must not be before the start date.");
    if (ChronoUnit.DAYS.between(a, b) >= 366) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a range of at most 366 days.");
    return stats.profileViews(content.portfolio(me), a, b);
  }
}
