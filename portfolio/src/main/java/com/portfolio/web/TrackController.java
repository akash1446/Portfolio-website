package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.PortfolioRepo;
import com.portfolio.service.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
/** Anonymous tracking endpoints used by the public portfolio page (/t/**). They only write analytics rows for PUBLISHED portfolios. */
@RestController @RequestMapping("/t")
public class TrackController {
  public record Hit(String slug, String vid, String sid) {}
  public record Ev(String slug, String vid, String sid, String type, String label) {}
  public record Leave(Long id, String vid, String sid, Integer seconds) {}
  private final PortfolioRepo portfolios; private final AnalyticsService analytics; private final RateLimiter limiter;
  public TrackController(PortfolioRepo p, AnalyticsService a, RateLimiter l) { portfolios = p; analytics = a; limiter = l; }

  private void guard(String vid, String sid, HttpServletRequest req) {
    if (!AnalyticsService.validId(vid) || !AnalyticsService.validId(sid)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    if (!limiter.allow("t:" + req.getRemoteAddr(), 240, 60_000)) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
  }
  private Portfolio published(String slug) {
    if (slug == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    return portfolios.findBySlugAndPublishedTrue(slug).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
  }
  /** The owner's own visits are not counted. */
  private boolean isOwner(String slug, User me) { return me != null && portfolios.existsBySlugAndOwnerId(slug, me.id); }

  @PostMapping("/hit")
  ResponseEntity<?> hit(@RequestBody Hit h, @AuthenticationPrincipal User me, HttpServletRequest req) {
    guard(h.vid(), h.sid(), req); Portfolio p = published(h.slug());
    if (isOwner(h.slug(), me)) return ResponseEntity.noContent().build();
    return ResponseEntity.ok(Map.of("id", analytics.hit(p, h.vid(), h.sid())));
  }
  @PostMapping("/event")
  ResponseEntity<?> event(@RequestBody Ev e, @AuthenticationPrincipal User me, HttpServletRequest req) {
    guard(e.vid(), e.sid(), req); Portfolio p = published(e.slug());
    EventType type;
    try { type = EventType.valueOf(e.type()); } catch (RuntimeException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST); }
    if (!AnalyticsService.CLIENT_EVENTS.contains(type)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    String label = null;
    if (type == EventType.SECTION_VIEW) { if (e.label() == null || !AnalyticsService.SECTION_LABELS.contains(e.label())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST); label = e.label(); }
    if (isOwner(e.slug(), me)) return ResponseEntity.noContent().build();
    analytics.event(p, e.vid(), e.sid(), type, label);
    return ResponseEntity.noContent().build();
  }
  @PostMapping("/leave")
  ResponseEntity<?> leave(@RequestBody Leave l, HttpServletRequest req) {
    guard(l.vid(), l.sid(), req);
    analytics.leave(l.id(), l.vid(), l.sid(), l.seconds() == null ? 0 : l.seconds());
    return ResponseEntity.noContent().build();
  }
}
