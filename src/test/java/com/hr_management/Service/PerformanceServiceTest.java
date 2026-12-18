package com.hr_management.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import com.hr_management.DTO.GoalCompletionRequest;
import com.hr_management.DTO.GoalRating;
import com.hr_management.DTO.RatingsRequest;
import com.hr_management.DTO.ReviewResponse;
import com.hr_management.ENUM.ReviewStatus;
import com.hr_management.Entity.Employee;
import com.hr_management.Entity.PerformanceReview;
import com.hr_management.Entity.ReviewGoal;
import com.hr_management.Entity.UserAuth;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.FeedbackRepository;
import com.hr_management.Service.NotificationService;
import com.hr_management.Repository.PerformanceReviewRepository;

@ExtendWith(MockitoExtension.class)
class PerformanceServiceTest {

    @Mock
    private PerformanceReviewRepository reviewRepo;

    @Mock
    private FeedbackRepository feedbackRepo;

    @Mock
    private EmployeeRepository employeeRepo;

    @Mock
    private NotificationService notificationService;

    private PerformanceService service;
    private PerformanceReview review;

    @BeforeEach
    void setUp() {
        service = new PerformanceService(reviewRepo, feedbackRepo, employeeRepo, notificationService);
        Employee employee = Employee.builder()
                .id(12L)
                .firstName("Ravi")
                .lastName("Kumar")
                .userAuth(UserAuth.builder().userEmail("ravi@example.com").build())
                .build();
        review = PerformanceReview.builder()
                .id(34L)
                .employee(employee)
                .period("2026-H2")
                .status(ReviewStatus.GOALS_SET)
                .reviewedBy("hr@example.com")
                .createdAt(LocalDateTime.now())
                .goals(new ArrayList<>())
                .build();
        review.getGoals().add(ReviewGoal.builder()
                .id(101L).review(review).title("Finish onboarding").weight(60).build());
        review.getGoals().add(ReviewGoal.builder()
                .id(102L).review(review).title("Improve test coverage").weight(40).build());
    }

    @Test
    void employeeCanSubmitCompletionNotesForTheirOwnGoals() {
        stubReviewLookup();
        stubSave();
        ReviewResponse response = service.submitCompletion(
                34L, "ravi@example.com", new GoalCompletionRequest("Finished both assigned goals."));

        assertNotNull(response.submittedAt());
        assertEquals("Finished both assigned goals.", response.completionNotes());
    }

    @Test
    void hrCanSubmitCompletionNotesForAnAdminAssignedGoal() {
        stubReviewLookup();
        review.getEmployee().getUserAuth().setUserEmail("hr@example.com");
        stubSave();

        ReviewResponse response = service.submitCompletion(
                34L, "hr@example.com", new GoalCompletionRequest("Completed HR goals."));

        assertNotNull(response.submittedAt());
        assertEquals("Completed HR goals.", response.completionNotes());
    }

    @Test
    void submissionQueueExcludesTheCurrentReviewersOwnGoals() {
        when(reviewRepo.findSubmissionsForReviewer(
                eq(ReviewStatus.GOALS_SET), eq("hr@example.com"), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.submissions("hr@example.com", 0, 10);

        verify(reviewRepo).findSubmissionsForReviewer(
                eq(ReviewStatus.GOALS_SET), eq("hr@example.com"), any(Pageable.class));
    }

    @Test
    void hrCannotRateGoalsBeforeEmployeeSubmitsThem() {
        stubReviewLookup();
        assertThrows(ResponseStatusException.class, () -> service.rate(
                34L,
                new RatingsRequest(List.of(new GoalRating(101L, 4), new GoalRating(102L, 5)), null),
                "hr@example.com"));
    }

    @Test
    void hrRatingCompletesReviewWithWeightedFinalScore() {
        stubReviewLookup();
        stubSave();
        review.setSubmittedAt(LocalDateTime.now());

        ReviewResponse response = service.rate(
                34L,
                new RatingsRequest(List.of(new GoalRating(101L, 4), new GoalRating(102L, 5)), "Strong work."),
                "hr@example.com");

        assertEquals("COMPLETED", response.status());
        assertEquals(new java.math.BigDecimal("4.40"), response.finalScore());
    }

    private void stubSave() {
        when(reviewRepo.save(any(PerformanceReview.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void stubReviewLookup() {
        when(reviewRepo.findById(34L)).thenReturn(Optional.of(review));
    }
}
