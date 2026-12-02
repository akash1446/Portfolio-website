package com.portfolio.web.admin;
import com.portfolio.dto.AdminDtos.*;
import com.portfolio.model.*;
import com.portfolio.service.AdminContentService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController @RequestMapping("/api/admin/education")
public class EducationApi {
  private final AdminContentService svc;
  public EducationApi(AdminContentService s) { svc = s; }
  @GetMapping List<EducationResponse> list(@AuthenticationPrincipal User me) { return svc.educationList(svc.portfolio(me)); }
  @PostMapping @ResponseStatus(HttpStatus.CREATED) EducationResponse create(@AuthenticationPrincipal User me, @Valid @RequestBody EducationRequest r) { return svc.createEducation(svc.portfolio(me), r); }
  @PutMapping("/{id}") EducationResponse update(@AuthenticationPrincipal User me, @PathVariable Long id, @Valid @RequestBody EducationRequest r) { return svc.updateEducation(me, id, r); }
  @DeleteMapping("/{id}") ResponseEntity<Void> delete(@AuthenticationPrincipal User me, @PathVariable Long id) { svc.deleteEducation(me, id); return ResponseEntity.noContent().build(); }

  @PostMapping("/{id}/certificate") EducationResponse upload(@AuthenticationPrincipal User me, @PathVariable Long id, @RequestParam("file") MultipartFile file) throws IOException { return svc.setCertificate(me, id, file); }
  @DeleteMapping("/{id}/certificate") ResponseEntity<Void> removeCertificate(@AuthenticationPrincipal User me, @PathVariable Long id) { svc.deleteCertificate(me, id); return ResponseEntity.noContent().build(); }
  /** Private: only the owner can open a certificate. */
  @GetMapping("/{id}/certificate") ResponseEntity<byte[]> certificate(@AuthenticationPrincipal User me, @PathVariable Long id, @RequestParam(defaultValue = "false") boolean download) {
    CertificateFile c = svc.certificate(me, id);
    ContentDisposition cd = (download ? ContentDisposition.attachment() : ContentDisposition.inline()).filename(c.fileName, java.nio.charset.StandardCharsets.UTF_8).build();
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).header(HttpHeaders.CACHE_CONTROL, "private, no-store").contentType(MediaType.parseMediaType(c.contentType)).contentLength(c.data.length).body(c.data);
  }
}
