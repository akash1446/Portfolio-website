package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
/** The current resume PDF of a portfolio (one row per portfolio). "version" goes up by one each time the resume is replaced. */
@Entity @Table(name = "pf_resume_files")
public class ResumeFile {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id", unique = true) public Portfolio portfolio;
  @Column(nullable = false) public int version = 1;
  @Column(name = "file_name", nullable = false, length = 200) public String fileName;
  @Column(name = "size_bytes", nullable = false) public long sizeBytes;
  @Column(name = "uploaded_at", nullable = false) public Instant uploadedAt = Instant.now();
  @Lob @Column(nullable = false, length = 16777215) public byte[] data;
}
