package com.portfolio.service;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {
  private static final Pattern ID = Pattern.compile("^[A-Za-z0-9-]{16,64}$");
  public static final Set<EventType> CLIENT_EVENTS = EnumSet.of(EventType.SECTION_VIEW, EventType.EMAIL_CLICK, EventType.LINKEDIN_CLICK, EventType.GITHUB_CLICK, EventType.RESUME_DOWNLOAD);
  public static final Set<String> SECTION_LABELS;
  static {
    Set<String> s = Arrays.stream(SectionType.values()).map(Enum::name).collect(Collectors.toCollection(HashSet::new));
    s.add("CONTACT_FORM"); SECTION_LABELS = Set.copyOf(s);
  }
  private final PortfolioVisitorRepo visitors; private final PageViewRepo views; private final EventRepo events;
  private final ZoneId zone = ZoneId.systemDefault();
  public AnalyticsService(PortfolioVisitorRepo v, PageViewRepo pv, EventRepo e) { visitors = v; views = pv; events = e; }

  public static boolean validId(String s) { return s != null && ID.matcher(s).matches(); }
  public LocalDate today() { return LocalDate.now(zone); }

  /** Records the visitor (first and last seen) and one page view. Returns the page-view id used later to store the time spent. */
  public Long hit(Portfolio p, String vid, String sid) {
    Instant now = Instant.now();
    PortfolioVisitor v = visitors.findByPortfolioIdAndVisitorId(p.id, vid).orElse(null);
    if (v == null) { v = new PortfolioVisitor(); v.portfolio = p; v.visitorId = vid; v.firstSeen = now; }
    v.lastSeen = now;
    try { visitors.save(v); } catch (DataIntegrityViolationException ignored) { /* same visitor registered by a parallel request */ }
    PortfolioPageView pv = new PortfolioPageView(); pv.portfolio = p; pv.visitorId = vid; pv.sessionId = sid; pv.viewedAt = now;
    return views.save(pv).id;
  }
  public void event(Portfolio p, String vid, String sid, EventType type, String label) {
    PortfolioEvent e = new PortfolioEvent(); e.portfolio = p; e.visitorId = validId(vid) ? vid : null; e.sessionId = validId(sid) ? sid : null;
    e.eventType = type; e.label = label; events.save(e);
  }
  public void leave(Long id, String vid, String sid, int seconds) {
    if (id == null) return;
    views.findByIdAndVisitorIdAndSessionId(id, vid, sid).ifPresent(pv -> {
      int s = Math.max(0, Math.min(seconds, 3600));
      if (pv.durationSeconds == null || s > pv.durationSeconds) { pv.durationSeconds = s; views.save(pv); }
    });
  }

  /** Builds the whole dashboard payload for one portfolio and an inclusive date range. Counts come from the raw tables. */
  public Map<String, Object> report(Long pid, LocalDate from, LocalDate to) {
    Instant a = from.atStartOfDay(zone).toInstant(), b = to.plusDays(1).atStartOfDay(zone).toInstant();
    List<LocalDate> days = from.datesUntil(to.plusDays(1)).toList();
    Map<LocalDate, int[]> d = new LinkedHashMap<>();            // [views, success, failed, clicks, sectionViews, durSum, durCount]
    Map<LocalDate, Set<String>> uniq = new HashMap<>();
    for (LocalDate day : days) { d.put(day, new int[7]); uniq.put(day, new HashSet<>()); }
    Set<String> allV = new HashSet<>(), allS = new HashSet<>(); Map<String, Set<String>> sessionsByV = new HashMap<>();
    long dur = 0, durN = 0; int totalViews = 0;
    for (Object[] r : views.window(pid, a, b)) {
      LocalDate day = ((Instant) r[0]).atZone(zone).toLocalDate(); int[] x = d.get(day); if (x == null) continue;
      String v = (String) r[1], s = (String) r[2]; Integer secs = (Integer) r[3];
      x[0]++; totalViews++; uniq.get(day).add(v); allV.add(v); allS.add(s); sessionsByV.computeIfAbsent(v, k -> new HashSet<>()).add(s);
      if (secs != null && secs > 0) { x[5] += secs; x[6]++; dur += secs; durN++; }
    }
    Map<String, Integer> clicks = new LinkedHashMap<>();
    for (String k : List.of("EMAIL_CLICK", "LINKEDIN_CLICK", "GITHUB_CLICK", "RESUME_DOWNLOAD")) clicks.put(k, 0);
    Map<String, Integer> sections = new TreeMap<>(); int success = 0, failed = 0, clickTotal = 0;
    for (Object[] r : events.window(pid, a, b)) {
      int[] x = d.get(((Instant) r[0]).atZone(zone).toLocalDate()); if (x == null) continue;
      EventType type = (EventType) r[1]; String label = (String) r[2];
      switch (type) {
        case CONTACT_SUCCESS -> { success++; x[1]++; }
        case CONTACT_FAILED -> { failed++; x[2]++; }
        case SECTION_VIEW -> { x[4]++; if (label != null) sections.merge(label, 1, Integer::sum); }
        default -> { clicks.merge(type.name(), 1, Integer::sum); x[3]++; clickTotal++; }
      }
    }
    Set<String> returning = new HashSet<>();
    sessionsByV.forEach((v, ss) -> { if (ss.size() > 1) returning.add(v); });
    List<String> ids = new ArrayList<>(allV);
    for (int i = 0; i < ids.size(); i += 500) returning.addAll(visitors.seenBefore(pid, a, ids.subList(i, Math.min(i + 500, ids.size()))));

    // daily, weekly, monthly series
    List<Object> dl = new ArrayList<>(), dv = new ArrayList<>(), du = new ArrayList<>(), ds = new ArrayList<>(), df = new ArrayList<>(), dc = new ArrayList<>(), da = new ArrayList<>(), dsv = new ArrayList<>();
    Map<LocalDate, int[]> wk = new LinkedHashMap<>(); Map<LocalDate, Set<String>> wu = new HashMap<>();
    Map<LocalDate, int[]> mo = new LinkedHashMap<>(); Map<LocalDate, Set<String>> mu = new HashMap<>();
    for (LocalDate day : days) {
      int[] x = d.get(day); Set<String> u = uniq.get(day);
      dl.add(day.toString()); dv.add(x[0]); du.add(u.size()); ds.add(x[1]); df.add(x[2]); dc.add(x[3]); da.add(x[6] == 0 ? 0 : Math.round(x[5] / (double) x[6])); dsv.add(x[4]);
      LocalDate w = day.with(DayOfWeek.MONDAY), m = day.withDayOfMonth(1);
      wk.computeIfAbsent(w, k -> new int[1])[0] += x[0]; wu.computeIfAbsent(w, k -> new HashSet<>()).addAll(u);
      mo.computeIfAbsent(m, k -> new int[1])[0] += x[0]; mu.computeIfAbsent(m, k -> new HashSet<>()).addAll(u);
    }
    Map<String, Object> weekly = series(wk, wu, true), monthly = series(mo, mu, false);

    Instant t0 = today().atStartOfDay(zone).toInstant(), t1 = today().plusDays(1).atStartOfDay(zone).toInstant();
    int visits = allS.size(); long linkClicks = clicks.get("EMAIL_CLICK") + clicks.get("LINKEDIN_CLICK") + clicks.get("GITHUB_CLICK");
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("range", Map.of("from", from.toString(), "to", to.toString()));
    out.put("empty", totalViews == 0 && success == 0 && failed == 0 && clickTotal == 0 && sections.isEmpty());
    out.put("cards", Map.of("visits", visits, "unique", allV.size(), "pageViews", totalViews, "messages", success, "emailClicks", clicks.get("EMAIL_CLICK"), "resumeDownloads", clicks.get("RESUME_DOWNLOAD")));
    out.put("extra", Map.of("today", views.uniqueVisitors(pid, t0, t1), "week", views.uniqueVisitors(pid, t0.minus(Duration.ofDays(6)), t1),
        "month", views.uniqueVisitors(pid, t0.minus(Duration.ofDays(29)), t1), "returning", returning.size(), "avgDuration", durN == 0 ? 0 : Math.round(dur / (double) durN)));
    out.put("contact", Map.of("submissions", success + failed, "success", success, "failed", failed, "email", clicks.get("EMAIL_CLICK"), "linkedin", clicks.get("LINKEDIN_CLICK"),
        "github", clicks.get("GITHUB_CLICK"), "resume", clicks.get("RESUME_DOWNLOAD"), "conversionRate", visits == 0 ? 0.0 : Math.round(success * 1000.0 / visits) / 10.0, "linkClicks", linkClicks));
    out.put("sections", sections); out.put("clicks", clicks);
    Map<String, Object> daily = new LinkedHashMap<>();
    daily.put("labels", dl); daily.put("pageViews", dv); daily.put("unique", du); daily.put("contactSuccess", ds); daily.put("contactFailed", df);
    daily.put("clicks", dc); daily.put("avgDuration", da); daily.put("sectionViews", dsv);
    out.put("daily", daily); out.put("weekly", weekly); out.put("monthly", monthly);
    return out;
  }
  private Map<String, Object> series(Map<LocalDate, int[]> views, Map<LocalDate, Set<String>> uniq, boolean week) {
    List<Object> l = new ArrayList<>(), v = new ArrayList<>(), u = new ArrayList<>();
    views.forEach((k, x) -> { l.add(week ? "Week of " + k : k.toString().substring(0, 7)); v.add(x[0]); u.add(uniq.get(k).size()); });
    Map<String, Object> m = new LinkedHashMap<>(); m.put("labels", l); m.put("pageViews", v); m.put("unique", u); return m;
  }
}
