package com.portfolio.service;
import com.portfolio.dto.AdminDtos.*;
import com.portfolio.model.*;
import com.portfolio.repo.*;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
/** CRUD for education, projects, skills and experience. Every lookup of an existing record goes through a query that also checks the owner. */
@Service
public class AdminContentService {
  private final PortfolioRepo portfolios; private final EducationRepo education; private final CertificateRepo certs;
  private final ProjectRepo projects; private final SkillRepo skills; private final ExperienceRepo experience;
  public AdminContentService(PortfolioRepo p, EducationRepo e, CertificateRepo c, ProjectRepo pr, SkillRepo s, ExperienceRepo x) { portfolios = p; education = e; certs = c; projects = pr; skills = s; experience = x; }

  public Portfolio portfolio(User me) { return portfolios.findByOwnerId(me.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Portfolio not found.")); }
  private static String nz(String s) { return s == null || s.isBlank() ? null : s.trim(); }
  private static ResponseStatusException notFound(String what) { return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found."); }

  // ================= Education =================
  @Transactional(readOnly = true)
  public List<EducationResponse> educationList(Portfolio p) {
    Map<Long, CertificateRepo.Meta> m = certs.metaFor(p.id).stream().collect(Collectors.toMap(CertificateRepo.Meta::getEducationId, x -> x));
    return education.findByPortfolioIdOrderByStartYearDescIdDesc(p.id).stream().map(e -> eduDto(e, m.get(e.id))).toList();
  }
  private static EducationResponse eduDto(Education e, CertificateRepo.Meta c) {
    return new EducationResponse(e.id, e.institution, e.degree, e.specialization, e.startYear, e.endYear, e.grade, e.description,
        c == null ? null : new CertificateDto(c.getFileName(), c.getContentType(), c.getSizeBytes(), c.getUploadedAt()));
  }
  private void apply(Education e, EducationRequest r) {
    if (r.endYear() != null && r.endYear() < r.startYear()) throw FileChecks.bad("The end year cannot be before the start year.");
    e.institution = r.institution().trim(); e.degree = r.degree().trim(); e.specialization = nz(r.specialization());
    e.startYear = r.startYear(); e.endYear = r.endYear(); e.grade = nz(r.grade()); e.description = nz(r.description());
  }
  @Transactional
  public EducationResponse createEducation(Portfolio p, EducationRequest r) {
    Education e = new Education(); e.portfolio = p; apply(e, r); education.save(e); return eduDto(e, null);
  }
  @Transactional
  public EducationResponse updateEducation(User me, Long id, EducationRequest r) {
    Education e = education.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Education record"));
    apply(e, r); education.save(e);
    return eduDto(e, certs.metaFor(e.portfolio.id).stream().filter(c -> c.getEducationId().equals(e.id)).findFirst().orElse(null));
  }
  @Transactional
  public void deleteEducation(User me, Long id) {
    Education e = education.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Education record"));
    certs.findByEducationId(e.id).ifPresent(certs::delete);
    education.delete(e);
  }
  @Transactional
  public EducationResponse setCertificate(User me, Long id, MultipartFile file) throws IOException {
    Education e = education.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Education record"));
    if (file == null || file.isEmpty()) throw FileChecks.bad("Choose a certificate file (PDF, PNG or JPG).");
    if (file.getSize() > FileChecks.MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The certificate must be 5 MB or smaller.");
    byte[] bytes = file.getBytes(); String type = FileChecks.detect(bytes);
    if (type == null) throw FileChecks.bad("Only PDF, PNG or JPG files are accepted.");
    CertificateFile c = certs.findByEducationId(e.id).orElseGet(() -> { CertificateFile n = new CertificateFile(); n.portfolio = e.portfolio; n.education = e; return n; });
    c.fileName = FileChecks.safeName(file.getOriginalFilename(), "certificate", FileChecks.extensionFor(type)); c.contentType = type; c.sizeBytes = bytes.length; c.data = bytes; c.uploadedAt = Instant.now();
    certs.save(c);
    return eduDto(e, certs.metaFor(e.portfolio.id).stream().filter(m -> m.getEducationId().equals(e.id)).findFirst().orElse(null));
  }
  @Transactional
  public void deleteCertificate(User me, Long id) {
    CertificateFile c = certs.findByEducationIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Certificate"));
    certs.delete(c);
  }
  @Transactional(readOnly = true)
  public CertificateFile certificate(User me, Long id) { return certs.findByEducationIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Certificate")); }

  // ================= Projects =================
  public List<ProjectResponse> projectList(Portfolio p) { return projects.findByPortfolioIdOrderByIdAsc(p.id).stream().map(AdminContentService::dto).toList(); }
  private static ProjectResponse dto(Project x) { return new ProjectResponse(x.id, x.title, x.description, x.techStack, x.liveUrl, x.repoUrl); }
  private static void apply(Project x, ProjectRequest r) { x.title = r.title().trim(); x.description = nz(r.description()); x.techStack = nz(r.techStack()); x.liveUrl = nz(r.liveUrl()); x.repoUrl = nz(r.repoUrl()); }
  @Transactional public ProjectResponse createProject(Portfolio p, ProjectRequest r) { Project x = new Project(); x.portfolio = p; apply(x, r); return dto(projects.save(x)); }
  @Transactional public ProjectResponse updateProject(User me, Long id, ProjectRequest r) { Project x = projects.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Project")); apply(x, r); return dto(projects.save(x)); }
  @Transactional public void deleteProject(User me, Long id) { projects.delete(projects.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Project"))); }

  // ================= Skills =================
  public List<SkillResponse> skillList(Portfolio p) { return skills.findByPortfolioIdOrderByCategoryAscIdAsc(p.id).stream().map(AdminContentService::dto).toList(); }
  private static SkillResponse dto(Skill x) { return new SkillResponse(x.id, x.name, x.category, x.level); }
  private static void apply(Skill x, SkillRequest r) { x.name = r.name().trim(); x.category = r.category().trim(); x.level = r.level(); }
  @Transactional public SkillResponse createSkill(Portfolio p, SkillRequest r) { Skill x = new Skill(); x.portfolio = p; apply(x, r); return dto(skills.save(x)); }
  @Transactional public SkillResponse updateSkill(User me, Long id, SkillRequest r) { Skill x = skills.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Skill")); apply(x, r); return dto(skills.save(x)); }
  @Transactional public void deleteSkill(User me, Long id) { skills.delete(skills.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Skill"))); }

  // ================= Experience =================
  public List<ExperienceResponse> experienceList(Portfolio p) { return experience.findByPortfolioIdOrderByStartDateDescIdDesc(p.id).stream().map(AdminContentService::dto).toList(); }
  private static ExperienceResponse dto(Experience x) { return new ExperienceResponse(x.id, x.company, x.role, x.startDate, x.endDate, x.current, x.description); }
  private static void apply(Experience x, ExperienceRequest r) {
    if (!r.current() && r.endDate() == null) throw FileChecks.bad("Enter an end date, or tick \"I currently work here\".");
    if (r.endDate() != null && !r.current() && r.endDate().isBefore(r.startDate())) throw FileChecks.bad("The end date cannot be before the start date.");
    x.company = r.company().trim(); x.role = r.role().trim(); x.startDate = r.startDate(); x.current = r.current(); x.endDate = r.current() ? null : r.endDate(); x.description = nz(r.description());
  }
  @Transactional public ExperienceResponse createExperience(Portfolio p, ExperienceRequest r) { Experience x = new Experience(); x.portfolio = p; apply(x, r); return dto(experience.save(x)); }
  @Transactional public ExperienceResponse updateExperience(User me, Long id, ExperienceRequest r) { Experience x = experience.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Experience record")); apply(x, r); return dto(experience.save(x)); }
  @Transactional public void deleteExperience(User me, Long id) { experience.delete(experience.findByIdAndPortfolioOwnerId(id, me.id).orElseThrow(() -> notFound("Experience record"))); }
}
