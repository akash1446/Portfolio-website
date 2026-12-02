package com.portfolio.repo;
import com.portfolio.model.CertificateFile;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface CertificateRepo extends JpaRepository<CertificateFile, Long> {
  interface Meta { Long getEducationId(); String getFileName(); String getContentType(); long getSizeBytes(); Instant getUploadedAt(); }
  /** Metadata only: the file bytes are not loaded. */
  @Query("select c.education.id as educationId, c.fileName as fileName, c.contentType as contentType, c.sizeBytes as sizeBytes, c.uploadedAt as uploadedAt from CertificateFile c where c.portfolio.id = :pid")
  List<Meta> metaFor(@Param("pid") Long pid);
  Optional<CertificateFile> findByEducationIdAndPortfolioOwnerId(Long educationId, Long ownerId);
  Optional<CertificateFile> findByEducationId(Long educationId);
}
