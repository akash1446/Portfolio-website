package com.portfolio.repo;
import com.portfolio.model.ResumeFile;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface ResumeRepo extends JpaRepository<ResumeFile, Long> {
  interface Meta { int getVersion(); String getFileName(); long getSizeBytes(); Instant getUploadedAt(); }
  /** Metadata only: the PDF bytes are not loaded. */
  @Query("select r.version as version, r.fileName as fileName, r.sizeBytes as sizeBytes, r.uploadedAt as uploadedAt from ResumeFile r where r.portfolio.id = :pid")
  Optional<Meta> metaFor(@Param("pid") Long pid);
  Optional<ResumeFile> findByPortfolioId(Long portfolioId);
  boolean existsByPortfolioId(Long portfolioId);
}
