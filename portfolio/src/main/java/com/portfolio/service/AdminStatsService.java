package com.portfolio.service;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/** Numbers for the admin console pages. Everything is read from the visitor tables; nothing is made up. Visitors are anonymous random ids, never names or IP addresses. */
@Service
public class AdminStatsService {
  private final PageViewRepo views; private final PortfolioVisitorRepo visitors; private final EventRepo events; private final ContactMessageRepo messages;
  private final EducationRepo education; private final ProjectRepo projects; private final SkillRepo skills; private final ExperienceRepo experience; private final ResumeRepo resumes;
  private final ZoneId zone = ZoneId.systemDefault();
  public AdminStatsService(PageViewRepo v, PortfolioVisitorRepo vi, EventRepo e, ContactMessageRepo m, EducationRepo ed, ProjectRepo p, SkillRepo s, ExperienceRepo x, ResumeRepo r) {
    views = v; visitors = vi; events = e; messages = m; education = ed; projects = p; skills = s; experience = x; resumes = r;
  }
  private Instant start(LocalDate d) { return d.atStartOfDay(zone).toInstant(); }
  private static String shortId(String id) { return id == null ? "anonymous" : id.substring(0, Math.min(8, id.length())); }

  // ---------------------------------------------------------------- overview
  @Transactional(readOnly = true)
  public Map<String, Object> overview(Portfolio p) {
    Map<String, Object> cards = new LinkedHashMap<>();
    cards.put("profileViews", views.countByPortfolioId(p.id));
    cards.put("pageLoads", p.views);
    cards.put("resumeDownloads", events.countByPortfolioIdAndEventType(p.id, EventType.RESUME_DOWNLOAD));
    cards.put("projects", projects.countByPortfolioId(p.id));
    cards.put("skills", skills.countByPortfolioId(p.id));
    cards.put("education", education.countByPortfolioId(p.id));
    cards.put("experience", experience.countByPortfolioId(p.id));
    cards.put("messages", messages.countByPortfolioId(p.id));
    cards.put("unreadMessages", messages.countByPortfolioIdAndStatus(p.id, MessageStatus.UNREAD));
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("cards", cards);
    out.put("published", p.published); out.put("slug", p.slug); out.put("hasResume", resumes.existsByPortfolioId(p.id));
    out.put("recentVisitors", visitorRows(p.id, 5));
    List<Map<String, Object>> rm = new ArrayList<>();
    for (ContactMessage m : messages.findTop5ByPortfolioIdOrderByIdDesc(p.id)) rm.add(Map.of("id", m.id, "name", m.name, "email", m.email, "message", m.message, "status", m.status.name(), "createdAt", m.createdAt.toString()));
    out.put("recentMessages", rm);
    out.put("activities", activities(p.id));
    out.put("monthly", monthly(p.id, 12));
    return out;
  }
  private List<Map<String, Object>> activities(Long pid) {
    List<Object[]> all = new ArrayList<>();   // [Instant, text]
    for (PortfolioPageView v : views.findTop12ByPortfolioIdOrderByIdDesc(pid)) all.add(new Object[]{v.viewedAt, "Profile viewed by visitor " + shortId(v.visitorId)});
    for (PortfolioEvent e : events.findTop12ByPortfolioIdOrderByIdDesc(pid)) all.add(new Object[]{e.createdAt, describe(e)});
    all.sort((a, b) -> ((Instant) b[0]).compareTo((Instant) a[0]));
    List<Map<String, Object>> out = new ArrayList<>();
    for (Object[] a : all.subList(0, Math.min(12, all.size()))) out.add(Map.of("at", a[0].toString(), "text", a[1]));
    return out;
  }
  private static String describe(PortfolioEvent e) {
    return switch (e.eventType) {
      case SECTION_VIEW -> "Visitor viewed the " + (e.label == null ? "a" : e.label.toLowerCase().replace('_', ' ')) + " section";
      case EMAIL_CLICK -> "Email link clicked";
      case LINKEDIN_CLICK -> "LinkedIn link clicked";
      case GITHUB_CLICK -> "GitHub link clicked";
      case RESUME_DOWNLOAD -> "Resume download clicked";
      case CONTACT_SUCCESS -> "New contact message received";
      case CONTACT_FAILED -> "A contact form attempt was blocked";
    };
  }
  private List<Map<String, Object>> visitorRows(Long pid, int n) {
    List<PortfolioVisitor> vs = visitors.recent(pid, PageRequest.of(0, n));
    if (vs.isEmpty()) return List.of();
    Map<String, Object[]> st = new HashMap<>();
    for (Object[] r : views.statsFor(pid, vs.stream().map(v -> v.visitorId).toList())) st.put((String) r[0], r);
    List<Map<String, Object>> out = new ArrayList<>();
    for (PortfolioVisitor v : vs) {
      Object[] s = st.get(v.visitorId); Map<String, Object> m = new LinkedHashMap<>();
      m.put("visitor", shortId(v.visitorId)); m.put("firstSeen", v.firstSeen.toString()); m.put("lastSeen", v.lastSeen.toString());
      m.put("pageViews", s == null ? 0 : ((Number) s[1]).longValue()); m.put("visits", s == null ? 0 : ((Number) s[2]).longValue());
      m.put("avgSeconds", s == null || s[3] == null ? 0 : Math.round(((Number) s[3]).doubleValue()));
      m.put("returning", s != null && ((Number) s[2]).longValue() > 1);
      out.add(m);
    }
    return out;
  }

  // ------------------------------------------------------------- profile views
  @Transactional(readOnly = true)
  public Map<String, Object> profileViews(Portfolio p, LocalDate from, LocalDate to) {
    LocalDate today = LocalDate.now(zone); Long pid = p.id;
    Map<String, Object> cards = new LinkedHashMap<>();
    cards.put("total", views.countByPortfolioId(pid));
    cards.put("today", views.countInWindow(pid, start(today), start(today.plusDays(1))));
    cards.put("yesterday", views.countInWindow(pid, start(today.minusDays(1)), start(today)));
    cards.put("week", views.countInWindow(pid, start(today.with(DayOfWeek.MONDAY)), start(today.plusDays(1))));
    cards.put("month", views.countInWindow(pid, start(today.withDayOfMonth(1)), start(today.plusDays(1))));
    cards.put("unique", visitors.countByPortfolioId(pid));
    cards.put("returning", views.returningVisitorIds(pid).size());
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("cards", cards); out.put("visitors", visitorRows(pid, 50));
    // date-wise statistics for the chosen range
    Map<LocalDate, long[]> d = new LinkedHashMap<>(); Map<LocalDate, Set<String>> u = new HashMap<>();
    for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) { d.put(day, new long[3]); u.put(day, new HashSet<>()); }
    for (Object[] r : views.window(pid, start(from), start(to.plusDays(1)))) {
      LocalDate day = ((Instant) r[0]).atZone(zone).toLocalDate(); long[] x = d.get(day); if (x == null) continue;
      x[0]++; u.get(day).add((String) r[1]); Integer secs = (Integer) r[3]; if (secs != null && secs > 0) { x[1] += secs; x[2]++; }
    }
    List<Map<String, Object>> rows = new ArrayList<>();
    d.forEach((day, x) -> rows.add(Map.of("date", day.toString(), "pageViews", x[0], "unique", u.get(day).size(), "avgSeconds", x[2] == 0 ? 0 : Math.round(x[1] / (double) x[2]))));
    out.put("daily", rows); out.put("range", Map.of("from", from.toString(), "to", to.toString()));
    return out;
  }

  // -------------------------------------------------------------------- series
  /** Page views and unique visitors per month for the last n months, oldest first. */
  private List<Map<String, Object>> monthly(Long pid, int n) {
    LocalDate first = LocalDate.now(zone).withDayOfMonth(1).minusMonths(n - 1);
    Map<YearMonth, long[]> m = new LinkedHashMap<>(); Map<YearMonth, Set<String>> u = new HashMap<>();
    for (int i = 0; i < n; i++) { YearMonth ym = YearMonth.from(first.plusMonths(i)); m.put(ym, new long[1]); u.put(ym, new HashSet<>()); }
    for (Object[] r : views.window(pid, start(first), start(LocalDate.now(zone).plusDays(1)))) {
      YearMonth ym = YearMonth.from(((Instant) r[0]).atZone(zone)); long[] x = m.get(ym); if (x == null) continue; x[0]++; u.get(ym).add((String) r[1]);
    }
    List<Map<String, Object>> out = new ArrayList<>(); m.forEach((ym, x) -> out.add(Map.of("label", ym.toString(), "pageViews", x[0], "unique", u.get(ym).size()))); return out;
  }
  private List<Map<String, Object>> yearly(Long pid, int n) {
    int thisYear = LocalDate.now(zone).getYear();
    Map<Integer, long[]> m = new LinkedHashMap<>(); Map<Integer, Set<String>> u = new HashMap<>();
    for (int y = thisYear - n + 1; y <= thisYear; y++) { m.put(y, new long[1]); u.put(y, new HashSet<>()); }
    for (Object[] r : views.window(pid, start(LocalDate.of(thisYear - n + 1, 1, 1)), start(LocalDate.now(zone).plusDays(1)))) {
      int y = ((Instant) r[0]).atZone(zone).getYear(); long[] x = m.get(y); if (x == null) continue; x[0]++; u.get(y).add((String) r[1]);
    }
    List<Map<String, Object>> out = new ArrayList<>(); m.forEach((y, x) -> out.add(Map.of("label", String.valueOf(y), "pageViews", x[0], "unique", u.get(y).size()))); return out;
  }
  @Transactional(readOnly = true)
  public Map<String, Object> series(Portfolio p) {
    Map<String, Object> out = new LinkedHashMap<>(); out.put("monthly", monthly(p.id, 12)); out.put("yearly", yearly(p.id, 5));
    out.put("totalVisitors", visitors.countByPortfolioId(p.id)); out.put("resumeDownloads", events.countByPortfolioIdAndEventType(p.id, EventType.RESUME_DOWNLOAD));
    return out;
  }
  public LocalDate today() { return LocalDate.now(zone); }
}
