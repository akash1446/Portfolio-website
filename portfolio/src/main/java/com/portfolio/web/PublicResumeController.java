package com.portfolio.web;
import com.portfolio.model.*;
import com.portfolio.repo.PortfolioRepo;
import com.portfolio.service.ResumeService;
import java.nio.charset.StandardCharsets;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
/** The "Download resume" button of the public portfolio. Published portfolios only; the owner can also fetch it while unpublished (preview). */
@RestController
public class PublicResumeController {
  private final PortfolioRepo portfolios; private final ResumeService resumes;
  public PublicResumeController(PortfolioRepo p, ResumeService r) { portfolios = p; resumes = r; }
  @GetMapping("/portfolio/{slug}/resume")
  ResponseEntity<byte[]> download(@PathVariable String slug, @AuthenticationPrincipal User me) {
    Portfolio p = portfolios.findBySlugAndPublishedTrue(slug)
        .or(() -> me == null ? java.util.Optional.empty() : portfolios.findByOwnerId(me.id).filter(x -> x.slug.equals(slug)))
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    ResumeFile r = resumes.file(p);
    ContentDisposition cd = ContentDisposition.attachment().filename(r.fileName, StandardCharsets.UTF_8).build();
    return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, cd.toString()).header(HttpHeaders.CACHE_CONTROL, "no-cache").contentType(MediaType.APPLICATION_PDF).contentLength(r.data.length).body(r.data);
  }
}
