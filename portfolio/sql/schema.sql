-- Reference only: Hibernate creates these automatically (ddl-auto=update).
CREATE DATABASE IF NOT EXISTS portfolio_db CHARACTER SET utf8mb4;
USE portfolio_db;
CREATE TABLE users (id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(255) NOT NULL, email VARCHAR(255) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL, role ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER', enabled BIT NOT NULL DEFAULT 1);
CREATE TABLE portfolios (id BIGINT AUTO_INCREMENT PRIMARY KEY, owner_id BIGINT NOT NULL UNIQUE, slug VARCHAR(255) NOT NULL UNIQUE,
  title VARCHAR(255), headline VARCHAR(255), summary VARCHAR(4000), photo_url VARCHAR(255), resume_url VARCHAR(255),
  template VARCHAR(255) DEFAULT 'macos', published BIT NOT NULL DEFAULT 0, views BIGINT NOT NULL DEFAULT 0,
  CONSTRAINT fk_portfolio_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE);
CREATE TABLE sections (id BIGINT AUTO_INCREMENT PRIMARY KEY, portfolio_id BIGINT NOT NULL, type VARCHAR(255) NOT NULL,
  heading VARCHAR(255), body VARCHAR(4000), position INT NOT NULL DEFAULT 0, INDEX idx_sections_portfolio (portfolio_id),
  CONSTRAINT fk_section_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE);

-- ===== Admin console tables (added by the admin dashboard upgrade) =====
-- Hibernate creates these automatically (ddl-auto=update). Run this file only if you manage the schema by hand.
-- Files (resume PDF, certificates) are stored in MEDIUMBLOB columns (16 MB). MySQL 8 default max_allowed_packet (64 MB) is enough for the 5 MB limit.
CREATE TABLE pf_education (id BIGINT AUTO_INCREMENT PRIMARY KEY, portfolio_id BIGINT NOT NULL, institution VARCHAR(150) NOT NULL, degree VARCHAR(120) NOT NULL,
  specialization VARCHAR(120), start_year INT NOT NULL, end_year INT NULL, grade VARCHAR(60), description VARCHAR(2000), created_at DATETIME(6) NOT NULL,
  INDEX idx_edu_portfolio (portfolio_id), CONSTRAINT fk_edu_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE);
CREATE TABLE pf_certificate_files (id BIGINT AUTO_INCREMENT PRIMARY KEY, portfolio_id BIGINT NOT NULL, education_id BIGINT NOT NULL UNIQUE,
  file_name VARCHAR(200) NOT NULL, content_type VARCHAR(60) NOT NULL, size_bytes BIGINT NOT NULL, uploaded_at DATETIME(6) NOT NULL, data MEDIUMBLOB NOT NULL,
  CONSTRAINT fk_cert_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE,
  CONSTRAINT fk_cert_education FOREIGN KEY (education_id) REFERENCES pf_education(id) ON DELETE CASCADE);
CREATE TABLE pf_resume_files (id BIGINT AUTO_INCREMENT PRIMARY KEY, portfolio_id BIGINT NOT NULL UNIQUE, version INT NOT NULL DEFAULT 1,
  file_name VARCHAR(200) NOT NULL, size_bytes BIGINT NOT NULL, uploaded_at DATETIME(6) NOT NULL, data MEDIUMBLOB NOT NULL,
  CONSTRAINT fk_resume_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE);
CREATE TABLE pf_projects (id BIGINT AUTO_INCREMENT PRIMARY KEY, portfolio_id BIGINT NOT NULL, title VARCHAR(120) NOT NULL, description VARCHAR(2000),
  tech_stack VARCHAR(250), live_url VARCHAR(255), repo_url VARCHAR(255), created_at DATETIME(6) NOT NULL,
  INDEX idx_proj_portfolio (portfolio_id), CONSTRAINT fk_proj_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE);
CREATE TABLE pf_skills (id BIGINT AUTO_INCREMENT PRIMARY KEY, portfolio_id BIGINT NOT NULL, name VARCHAR(60) NOT NULL, category VARCHAR(60) NOT NULL, level INT NOT NULL DEFAULT 3,
  INDEX idx_skill_portfolio (portfolio_id), CONSTRAINT fk_skill_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE);
CREATE TABLE pf_experiences (id BIGINT AUTO_INCREMENT PRIMARY KEY, portfolio_id BIGINT NOT NULL, company VARCHAR(120) NOT NULL, role VARCHAR(120) NOT NULL,
  start_date DATE NOT NULL, end_date DATE NULL, is_current BIT NOT NULL DEFAULT 0, description VARCHAR(2000),
  INDEX idx_exp_portfolio (portfolio_id), CONSTRAINT fk_exp_portfolio FOREIGN KEY (portfolio_id) REFERENCES portfolios(id) ON DELETE CASCADE);
