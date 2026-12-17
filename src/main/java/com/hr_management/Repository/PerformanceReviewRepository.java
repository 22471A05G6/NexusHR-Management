package com.hr_management.Repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.hr_management.ENUM.ReviewStatus;
import com.hr_management.Entity.PerformanceReview;

public interface PerformanceReviewRepository extends JpaRepository<PerformanceReview, Long> {

    boolean existsByEmployee_IdAndPeriod(Long employeeId, String period);

    Page<PerformanceReview> findByEmployee_Id(Long employeeId, Pageable pageable);

    Page<PerformanceReview> findByPeriod(String period, Pageable pageable);

    Page<PerformanceReview> findByEmployee_IdAndPeriod(Long employeeId, String period, Pageable pageable);

    List<PerformanceReview> findByEmployee_IdAndStatusOrderByPeriodAsc(Long employeeId, ReviewStatus status);
}