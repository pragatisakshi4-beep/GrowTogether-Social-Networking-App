package com.growtogether.repository;

import com.growtogether.entity.Report;
import com.growtogether.entity.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {
    Page<Report> findByStatusOrderByCreatedAtDesc(ReportStatus status, Pageable pageable);
    Page<Report> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(ReportStatus status);
    boolean existsByReporterIdAndPostIdAndStatus(Long reporterId, Long postId, ReportStatus status);
}
