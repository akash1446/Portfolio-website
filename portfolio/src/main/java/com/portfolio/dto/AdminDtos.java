package com.portfolio.dto;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
/** Request and response objects of the admin REST API (/api/admin/**). Responses never expose entities or other users' data. */
public final class AdminDtos {
  private AdminDtos() {}
  public static final String HTTPS = "^$|^https://\\S+$";   // empty or an https link

  // ---------- Education ----------
  public record EducationRequest(
      @NotBlank @Size(max = 150) String institution,
      @NotBlank @Size(max = 120) String degree,
      @Size(max = 120) String specialization,
      @NotNull @Min(1950) @Max(2100) Integer startYear,
      @Min(1950) @Max(2100) Integer endYear,
      @Size(max = 60) String grade,
      @Size(max = 2000) String description) {}
  public record CertificateDto(String fileName, String contentType, long sizeBytes, Instant uploadedAt) {}
  public record EducationResponse(Long id, String institution, String degree, String specialization, Integer startYear, Integer endYear,
                                  String grade, String description, CertificateDto certificate) {}

  // ---------- Resume ----------
  public record ResumeResponse(boolean exists, int version, String fileName, long sizeBytes, Instant uploadedAt, String publicUrl) {}

  // ---------- Projects ----------
  public record ProjectRequest(
      @NotBlank @Size(max = 120) String title,
      @Size(max = 2000) String description,
      @Size(max = 250) String techStack,
      @Pattern(regexp = HTTPS, message = "must start with https://") @Size(max = 255) String liveUrl,
      @Pattern(regexp = HTTPS, message = "must start with https://") @Size(max = 255) String repoUrl) {}
  public record ProjectResponse(Long id, String title, String description, String techStack, String liveUrl, String repoUrl) {}

  // ---------- Skills ----------
  public record SkillRequest(
      @NotBlank @Size(max = 60) String name,
      @NotBlank @Size(max = 60) String category,
      @NotNull @Min(1) @Max(5) Integer level) {}
  public record SkillResponse(Long id, String name, String category, int level) {}

  // ---------- Experience ----------
  public record ExperienceRequest(
      @NotBlank @Size(max = 120) String company,
      @NotBlank @Size(max = 120) String role,
      @NotNull LocalDate startDate,
      LocalDate endDate,
      boolean current,
      @Size(max = 2000) String description) {}
  public record ExperienceResponse(Long id, String company, String role, LocalDate startDate, LocalDate endDate, boolean current, String description) {}

  // ---------- Messages ----------
  public record MessageResponse(Long id, String name, String email, String message, String status, Instant createdAt) {}
  public record MessageStatusRequest(@NotBlank @Pattern(regexp = "READ|UNREAD") String status) {}

  // ---------- Settings ----------
  public record SettingsRequest(
      @NotBlank @Size(min = 2, max = 80) String accountName,
      @NotBlank @Size(max = 80) String title,
      @NotBlank @Size(max = 60) String slug,
      @Size(max = 120) String headline,
      @Size(max = 4000) String summary,
      @Pattern(regexp = HTTPS, message = "must start with https://") @Size(max = 255) String photoUrl,
      @Pattern(regexp = HTTPS, message = "must start with https://") @Size(max = 255) String resumeUrl,
      @Email @Size(max = 120) String contactEmail,
      @Pattern(regexp = HTTPS, message = "must start with https://") @Size(max = 255) String linkedinUrl,
      @Pattern(regexp = HTTPS, message = "must start with https://") @Size(max = 255) String githubUrl,
      @NotBlank String template,
      boolean published) {}
  public record SettingsResponse(String email, String role, String accountName, String title, String slug, String headline, String summary, String photoUrl,
                                 String resumeUrl, String contactEmail, String linkedinUrl, String githubUrl, String template, boolean published, java.util.List<String> templates) {}
}
