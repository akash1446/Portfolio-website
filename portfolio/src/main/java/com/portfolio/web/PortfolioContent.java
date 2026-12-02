package com.portfolio.web;
import java.util.*;
/** Display-ready copy of the structured records (education, projects, skills, experience, resume) of one portfolio. Plain public fields so Thymeleaf can read them. */
public class PortfolioContent {
  public static class Edu { public final String period, degree, institution, grade, description;
    public Edu(String period, String degree, String institution, String grade, String description) { this.period = period; this.degree = degree; this.institution = institution; this.grade = grade; this.description = description; } }
  public static class Proj { public final String title, description, liveUrl, repoUrl; public final List<String> tech;
    public Proj(String title, String description, List<String> tech, String liveUrl, String repoUrl) { this.title = title; this.description = description; this.tech = tech; this.liveUrl = liveUrl; this.repoUrl = repoUrl; } }
  public static class SkillGroup { public final String category; public final List<String> names;
    public SkillGroup(String category, List<String> names) { this.category = category; this.names = names; } }
  public static class Exp { public final String title, company, period, description;
    public Exp(String title, String company, String period, String description) { this.title = title; this.company = company; this.period = period; this.description = description; } }

  public final List<Edu> education; public final List<Proj> projects; public final List<SkillGroup> skills; public final List<Exp> experience;
  /** Link the public "Download resume" button uses: the uploaded PDF if there is one, otherwise the external resume link from the profile, otherwise null. */
  public final String resumeHref;
  public PortfolioContent(List<Edu> e, List<Proj> p, List<SkillGroup> s, List<Exp> x, String resumeHref) { education = e; projects = p; skills = s; experience = x; this.resumeHref = resumeHref; }
  public static PortfolioContent empty(String resumeHref) { return new PortfolioContent(List.of(), List.of(), List.of(), List.of(), resumeHref); }
  public boolean isHasEducation() { return !education.isEmpty(); }
  public boolean isHasProjects() { return !projects.isEmpty(); }
  public boolean isHasSkills() { return !skills.isEmpty(); }
  public boolean isHasExperience() { return !experience.isEmpty(); }
}
