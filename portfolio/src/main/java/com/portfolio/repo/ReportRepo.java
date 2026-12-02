package com.portfolio.repo;
import com.portfolio.model.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ReportRepo extends JpaRepository<Report, Long> {
  List<Report> findAllByOrderByIdDesc();
  long countByStatus(ReportStatus status);
}
