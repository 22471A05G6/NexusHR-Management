package com.hr_management.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hr_management.Entity.Feedback;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    boolean existsByEmployee_IdAndGiverEmailAndPeriod(Long employeeId, String giverEmail, String period);

    List<Feedback> findByEmployee_IdOrderByPeriodAscCreatedAtAsc(Long employeeId);
}