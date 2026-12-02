package com.portfolio.model;
import jakarta.persistence.*;
import java.time.Instant;
/** Education certificate (PDF, PNG or JPEG), kept in its own table so listing education never loads file bytes. Private to the owner. */
@Entity @Table(name = "pf_certificate_files")
public class CertificateFile {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "portfolio_id") public Portfolio portfolio;
  @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "education_id", unique = true) public Education education;
  @Column(name = "file_name", nullable = false, length = 200) public String fileName;
  @Column(name = "content_type", nullable = false, length = 60) public String contentType;
  @Column(name = "size_bytes", nullable = false) public long sizeBytes;
  @Column(name = "uploaded_at", nullable = false) public Instant uploadedAt = Instant.now();
  @Lob @Column(nullable = false, length = 16777215) public byte[] data;
}
