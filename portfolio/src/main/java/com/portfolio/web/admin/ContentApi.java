package com.portfolio.web.admin;
import com.portfolio.dto.AdminDtos.*;
import com.portfolio.model.User;
import com.portfolio.service.AdminContentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
/** Projects, skills and experience. Same pattern for all three: list, create, update, delete. */
@RestController @RequestMapping("/api/admin")
public class ContentApi {
  private final AdminContentService svc;
  public ContentApi(AdminContentService s) { svc = s; }

  @GetMapping("/projects") List<ProjectResponse> projects(@AuthenticationPrincipal User me) { return svc.projectList(svc.portfolio(me)); }
  @PostMapping("/projects") @ResponseStatus(HttpStatus.CREATED) ProjectResponse addProject(@AuthenticationPrincipal User me, @Valid @RequestBody ProjectRequest r) { return svc.createProject(svc.portfolio(me), r); }
  @PutMapping("/projects/{id}") ProjectResponse editProject(@AuthenticationPrincipal User me, @PathVariable Long id, @Valid @RequestBody ProjectRequest r) { return svc.updateProject(me, id, r); }
  @DeleteMapping("/projects/{id}") ResponseEntity<Void> delProject(@AuthenticationPrincipal User me, @PathVariable Long id) { svc.deleteProject(me, id); return ResponseEntity.noContent().build(); }

  @GetMapping("/skills") List<SkillResponse> skills(@AuthenticationPrincipal User me) { return svc.skillList(svc.portfolio(me)); }
  @PostMapping("/skills") @ResponseStatus(HttpStatus.CREATED) SkillResponse addSkill(@AuthenticationPrincipal User me, @Valid @RequestBody SkillRequest r) { return svc.createSkill(svc.portfolio(me), r); }
  @PutMapping("/skills/{id}") SkillResponse editSkill(@AuthenticationPrincipal User me, @PathVariable Long id, @Valid @RequestBody SkillRequest r) { return svc.updateSkill(me, id, r); }
  @DeleteMapping("/skills/{id}") ResponseEntity<Void> delSkill(@AuthenticationPrincipal User me, @PathVariable Long id) { svc.deleteSkill(me, id); return ResponseEntity.noContent().build(); }

  @GetMapping("/experience") List<ExperienceResponse> experience(@AuthenticationPrincipal User me) { return svc.experienceList(svc.portfolio(me)); }
  @PostMapping("/experience") @ResponseStatus(HttpStatus.CREATED) ExperienceResponse addExperience(@AuthenticationPrincipal User me, @Valid @RequestBody ExperienceRequest r) { return svc.createExperience(svc.portfolio(me), r); }
  @PutMapping("/experience/{id}") ExperienceResponse editExperience(@AuthenticationPrincipal User me, @PathVariable Long id, @Valid @RequestBody ExperienceRequest r) { return svc.updateExperience(me, id, r); }
  @DeleteMapping("/experience/{id}") ResponseEntity<Void> delExperience(@AuthenticationPrincipal User me, @PathVariable Long id) { svc.deleteExperience(me, id); return ResponseEntity.noContent().build(); }
}
