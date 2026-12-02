package com.portfolio.web.admin;
import com.portfolio.dto.AdminDtos.ResumeResponse;
import com.portfolio.model.*;
import com.portfolio.service.*;
import java.io.IOException;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController @RequestMapping("/api/admin/resume")
public class ResumeApi {
  private final ResumeService resumes; private final AdminContentService content;
  public ResumeApi(ResumeService r, AdminContentService c) { resumes = r; content = c; }
  @GetMapping ResumeResponse meta(@AuthenticationPrincipal User me) { return resumes.meta(content.portfolio(me)); }
  /** Uploads the first resume, or replaces the current one (the version number goes up by one). */
  @PostMapping ResumeResponse upload(@AuthenticationPrincipal User me, @RequestParam("file") MultipartFile file) throws IOException { return resumes.save(content.portfolio(me), file); }
  @DeleteMapping ResponseEntity<Void> delete(@AuthenticationPrincipal User me) { resumes.delete(content.portfolio(me)); return ResponseEntity.noContent().build(); }
  /** Owner preview (inline) or download. The public download is GET /portfolio/{slug}/resume. */
  @GetMapping("/file") ResponseEntity<byte[]> file(@AuthenticationPrincipal User me, @RequestParam(defaultValue = "false") boolean download) {
    ResumeFile r = resumes.file(content.portfolio(me));
    ContentDisposition cd = (download ? ContentDisposition.attachment() : ContentDisposition.inline()).filename(r.fileName, java.nio.charset.StandardCharsets.UTF_8).build();
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).header(HttpHeaders.CACHE_CONTROL, "private, no-store").contentType(MediaType.APPLICATION_PDF).contentLength(r.data.length).body(r.data);
  }
}
