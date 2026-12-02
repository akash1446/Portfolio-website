package com.portfolio.web;
import com.portfolio.model.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Collectors;
import org.springframework.ui.Model;
/** Turns the owner's plain sections into the blocks used by the Futuristic template. Everything shown comes from the owner's own data. */
public final class PortfolioViewBuilder {
  private static final Set<String> GENERIC = Set.of("projects", "project", "experience", "work experience", "work", "internship", "internships", "internship experience");
  private static final Pattern GH = Pattern.compile("^https://github\\.com/([A-Za-z0-9-]+)/?.*$");
  public static class Item { public final String title; public final List<String> points; Item(String t, List<String> p) { title = t; points = p; } }
  public static class Group { public final String type, title; public final List<String> items; Group(String ty, String t, List<String> i) { type = ty; title = t; items = i; } }
  public static class View {
    public String githubUser, initial, typed, about = "";
    public List<Group> skills = new ArrayList<>(), more = new ArrayList<>(), contact = new ArrayList<>();
    public List<Item> projects = new ArrayList<>(), timeline = new ArrayList<>();
    public int projectCount, skillCount, certCount;
    public boolean hasAbout, hasSkills, hasProjects, hasTimeline, hasMore, hasGithub, hasEducation;
    /** Education records from the admin console, newest first, shown as a timeline. */
    public List<PortfolioContent.Edu> education = new ArrayList<>();
  }
  private PortfolioViewBuilder() {}

  /** Adds the view model for the Futuristic template and returns the Thymeleaf view name to render. */
  public static String view(Portfolio p, List<Section> secs, Model m) { return view(p, secs, PortfolioContent.empty(p.resumeUrl), m); }
  public static String view(Portfolio p, List<Section> secs, PortfolioContent ct, Model m) {
    m.addAttribute("content", ct);
    if (!"futuristic".equals(p.template)) return "public";
    m.addAttribute("v", build(p, secs, ct)); return "public-futuristic";
  }
  public static View build(Portfolio p, List<Section> secs) { return build(p, secs, PortfolioContent.empty(p.resumeUrl)); }
  /** Free-text sections first, then the structured records from the admin console are added to the same blocks. */
  public static View build(Portfolio p, List<Section> secs, PortfolioContent ct) {
    View v = new View();
    String title = p.title == null ? "" : p.title.trim();
    v.initial = title.isEmpty() ? "?" : title.substring(0, 1).toUpperCase();
    v.typed = typed(p.headline);
    if (p.githubUrl != null) { Matcher g = GH.matcher(p.githubUrl.trim()); if (g.matches()) v.githubUser = g.group(1); }
    Map<String, List<String>> skills = new LinkedHashMap<>(); StringBuilder about = new StringBuilder();
    for (Section s : secs) {
      switch (s.type) {
        case ABOUT -> { if (s.body != null && !s.body.isBlank()) about.append(about.length() > 0 ? "\n\n" : "").append(s.body.trim()); }
        case SKILLS -> { for (String l : lines(s.body)) {
          int c = l.indexOf(':'); String t = c > 0 ? l.substring(0, c).trim() : (blank(s.heading) ? "Skills" : s.heading.trim());
          skills.computeIfAbsent(t, k -> new ArrayList<>()).addAll(split(c > 0 ? l.substring(c + 1) : l)); } }
        case PROJECTS -> v.projects.addAll(items(s));
        case EXPERIENCE, INTERNSHIP -> v.timeline.addAll(items(s));
        case EDUCATION, CERTIFICATIONS, ACHIEVEMENTS, SERVICES -> { List<String> ls = lines(s.body);
          if (!ls.isEmpty()) v.more.add(new Group(s.type.name(), blank(s.heading) ? s.type.label : s.heading.trim(), ls));
          if (s.type == SectionType.CERTIFICATIONS) v.certCount += ls.size(); }
        case CONTACT, SOCIAL -> { List<String> ls = lines(s.body); if (!ls.isEmpty()) v.contact.add(new Group(s.type.name(), s.type.label, ls)); }
      }
    }
    for (PortfolioContent.SkillGroup g : ct.skills) skills.computeIfAbsent(g.category, k -> new ArrayList<>()).addAll(g.names);
    skills.forEach((k, items) -> { v.skills.add(new Group("SKILLS", k, items)); v.skillCount += items.size(); });
    for (PortfolioContent.Proj x : ct.projects) {
      List<String> pts = new ArrayList<>();
      if (!blank(x.description)) pts.add(x.description);
      if (!x.tech.isEmpty()) pts.add("Tech: " + String.join(", ", x.tech));
      if (!blank(x.liveUrl)) pts.add("Live: " + x.liveUrl);
      if (!blank(x.repoUrl)) pts.add("Code: " + x.repoUrl);
      v.projects.add(new Item(x.title, pts));
    }
    for (PortfolioContent.Exp x : ct.experience) {
      List<String> pts = new ArrayList<>(); pts.add(x.company + " | " + x.period);
      if (!blank(x.description)) pts.addAll(lines(x.description));
      v.timeline.add(new Item(x.title, pts));
    }
    v.education = ct.education; v.hasEducation = !ct.education.isEmpty();
    v.about = about.toString(); v.projectCount = v.projects.size();
    v.hasAbout = !blank(p.summary) || !v.about.isEmpty(); v.hasSkills = !v.skills.isEmpty(); v.hasProjects = !v.projects.isEmpty();
    v.hasTimeline = !v.timeline.isEmpty(); v.hasMore = !v.more.isEmpty(); v.hasGithub = v.githubUser != null;
    return v;
  }
  private static boolean blank(String s) { return s == null || s.isBlank(); }
  static String typed(String headline) {
    if (blank(headline)) return "Developer";
    return Arrays.stream(headline.split("[|,]")).map(String::trim).filter(x -> !x.isEmpty()).collect(Collectors.joining("|"));
  }
  static List<String> lines(String body) {
    if (body == null) return List.of();
    return Arrays.stream(body.split("\\R")).map(l -> l.replaceFirst("^[\\s\\-*\u2022]+", "").trim()).filter(l -> !l.isEmpty()).toList();
  }
  static List<String> split(String s) { return Arrays.stream(s.split("[,;]")).map(String::trim).filter(x -> !x.isEmpty()).toList(); }
  /** One item per section when it has its own heading; one item per line when the heading is generic (for example just "Projects"). */
  static List<Item> items(Section s) {
    List<String> ls = lines(s.body); List<Item> out = new ArrayList<>();
    if (ls.isEmpty()) return out;
    String h = blank(s.heading) ? "" : s.heading.trim();
    if (!h.isEmpty() && !GENERIC.contains(h.toLowerCase())) { out.add(new Item(h, ls)); return out; }
    for (String l : ls) {
      int cut = -1, len = 0;
      for (String sep : new String[]{" \u2013 ", " \u2014 ", " - ", ": "}) { int i = l.indexOf(sep); if (i > 0 && (cut < 0 || i < cut)) { cut = i; len = sep.length(); } }
      if (cut > 0 && l.substring(cut + len).trim().length() > 0) out.add(new Item(l.substring(0, cut).trim(), List.of(l.substring(cut + len).trim())));
      else out.add(new Item(l, List.of()));
    }
    return out;
  }
}
