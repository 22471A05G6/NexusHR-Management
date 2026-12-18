package com.hr_management.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hr_management.DTO.WorkforceInsightsResponse;
import com.hr_management.ENUM.EmployeeStatus;
import com.hr_management.ENUM.LeaveStatus;
import com.hr_management.ENUM.ReviewStatus;
import com.hr_management.Entity.Feedback;
import com.hr_management.Entity.PerformanceReview;
import com.hr_management.Repository.AttendanceRepository;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.FeedbackRepository;
import com.hr_management.Repository.LeaveRequestRepository;
import com.hr_management.Repository.PerformanceReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkforceInsightsService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final EmployeeRepository employeeRepo;
    private final AttendanceRepository attendanceRepo;
    private final LeaveRequestRepository leaveRepo;
    private final PerformanceReviewRepository reviewRepo;
    private final FeedbackRepository feedbackRepo;

    public WorkforceInsightsResponse summary() {
        LocalDate today = LocalDate.now(ZONE);
        long activeEmployees = employeeRepo.countByStatusAndJoiningDateLessThanEqual(EmployeeStatus.ACTIVE, today);
        long checkedIn = attendanceRepo.findByAttendanceDate(today).stream()
                .map(record -> record.getEmployee().getId()).distinct().count();
        double attendanceRate = activeEmployees == 0 ? 0
                : round(checkedIn * 100.0 / activeEmployees);

        List<PerformanceReview> completedReviews = reviewRepo.findAll().stream()
                .filter(review -> review.getStatus() == ReviewStatus.COMPLETED && review.getFinalScore() != null)
                .toList();
        BigDecimal averageScore = completedReviews.isEmpty() ? null
                : completedReviews.stream().map(PerformanceReview::getFinalScore)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(completedReviews.size()), 2, RoundingMode.HALF_UP);

        List<Feedback> feedback = feedbackRepo.findAll();
        Double feedbackIndex = feedback.isEmpty() ? null
                : round(feedback.stream().mapToInt(Feedback::getRating).average().orElse(0) * 20.0);

        return new WorkforceInsightsResponse(
                activeEmployees,
                checkedIn,
                attendanceRate,
                leaveRepo.countByStatus(LeaveStatus.PENDING),
                completedReviews.size(),
                averageScore,
                feedbackIndex);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
