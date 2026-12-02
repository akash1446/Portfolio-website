package com.portfolio.service;
import com.portfolio.dto.AdminDtos.ResumeResponse;
import com.portfolio.model.*;
import com.portfolio.repo.ResumeRepo;
import java.io.IOException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
/** One resume PDF per portfolio. Uploading again replaces the file and raises the version number. */
@Service
public class ResumeService {
  private final ResumeRepo resumes;
  public ResumeService(ResumeRepo r) { resumes = r; }

  public static String publicUrl(Portfolio p) { return "/portfolio/" + p.slug + "/resume"; }

  @Transactional(readOnly = true)
  public ResumeResponse meta(Portfolio p) {
    return resumes.metaFor(p.id).map(m -> new ResumeResponse(true, m.getVersion(), m.getFileName(), m.getSizeBytes(), m.getUploadedAt(), publicUrl(p)))
        .orElse(new ResumeResponse(false, 0, null, 0, null, null));
  }
  @Transactional
  public ResumeResponse save(Portfolio p, MultipartFile file) throws IOException {
    if (file == null || file.isEmpty()) throw FileChecks.bad("Choose a PDF file to upload.");
    if (file.getSize() > FileChecks.MAX_BYTES) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "The resume must be 5 MB or smaller.");
    byte[] bytes = file.getBytes();
    if (!FileChecks.isPdf(bytes)) throw FileChecks.bad("Only PDF files are accepted.");
    ResumeFile r = resumes.findByPortfolioId(p.id).orElse(null);
    if (r == null) { r = new ResumeFile(); r.portfolio = p; r.version = 1; } else r.version = r.version + 1;
    r.fileName = FileChecks.safeName(file.getOriginalFilename(), "resume", ".pdf"); r.sizeBytes = bytes.length; r.data = bytes; r.uploadedAt = Instant.now();
    resumes.save(r);
    return meta(p);
  }
  @Transactional
  public void delete(Portfolio p) {
    ResumeFile r = resumes.findByPortfolioId(p.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No resume has been uploaded."));
    resumes.delete(r);
  }
  @Transactional(readOnly = true)
  public ResumeFile file(Portfolio p) {
    return resumes.findByPortfolioId(p.id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No resume has been uploaded."));
  }
  public boolean exists(Portfolio p) { return resumes.existsByPortfolioId(p.id); }
}
