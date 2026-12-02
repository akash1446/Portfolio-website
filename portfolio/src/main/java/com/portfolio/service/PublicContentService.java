package com.portfolio.service;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import com.portfolio.web.PortfolioContent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
/** Builds what the public portfolio shows from the records managed in the admin console. */
@Service
public class PublicContentService {
  private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
  private final EducationRepo education; private final ProjectRepo projects; private final SkillRepo skills; private final ExperienceRepo experience; private final ResumeRepo resumes;
  public PublicContentService(EducationRepo e, ProjectRepo p, SkillRepo s, ExperienceRepo x, ResumeRepo r) { education = e; projects = p; skills = s; experience = x; resumes = r; }

  @Transactional(readOnly = true)
  public PortfolioContent load(Portfolio p) {
    List<Education> edu = new ArrayList<>(education.findByPortfolioIdOrderByStartYearDescIdDesc(p.id));
    edu.sort(Comparator.comparingInt((Education e) -> e.endYear == null ? 9999 : e.endYear).thenComparingInt(e -> e.startYear).reversed());
    List<PortfolioContent.Edu> e = edu.stream().map(x -> new PortfolioContent.Edu(x.startYear + " \u2013 " + (x.endYear == null ? "Present" : x.endYear.toString()),
        x.degree + (x.specialization == null ? "" : " \u2014 " + x.specialization), x.institution, x.grade, x.description)).toList();
    List<PortfolioContent.Proj> pr = projects.findByPortfolioIdOrderByIdAsc(p.id).stream()
        .map(x -> new PortfolioContent.Proj(x.title, x.description, split(x.techStack), x.liveUrl, x.repoUrl)).toList();
    Map<String, List<String>> groups = new LinkedHashMap<>();
    for (Skill s : skills.findByPortfolioIdOrderByCategoryAscIdAsc(p.id)) groups.computeIfAbsent(s.category, k -> new ArrayList<>()).add(s.name);
    List<PortfolioContent.SkillGroup> sk = groups.entrySet().stream().map(en -> new PortfolioContent.SkillGroup(en.getKey(), en.getValue())).toList();
    List<PortfolioContent.Exp> ex = experience.findByPortfolioIdOrderByStartDateDescIdDesc(p.id).stream().map(x -> new PortfolioContent.Exp(x.role, x.company,
        MONTH.format(x.startDate) + " \u2013 " + (x.current || x.endDate == null ? "Present" : MONTH.format(x.endDate)), x.description)).toList();
    boolean uploaded = resumes.existsByPortfolioId(p.id);
    return new PortfolioContent(e, pr, sk, ex, uploaded ? ResumeService.publicUrl(p) : p.resumeUrl);
  }
  private static List<String> split(String s) {
    if (s == null) return List.of();
    return Arrays.stream(s.split("[,;]")).map(String::trim).filter(x -> !x.isEmpty()).toList();
  }
}
