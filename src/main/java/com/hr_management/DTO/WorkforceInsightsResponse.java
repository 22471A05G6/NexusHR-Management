package com.hr_management.DTO;

import java.math.BigDecimal;

public record WorkforceInsightsResponse(
        long activeEmployees,
        long checkedInToday,
        double attendanceRatePercent,
        long pendingLeaveRequests,
        long completedReviewCycles,
        BigDecimal averageFinalScore,
        Double feedbackEngagementIndex
) {}
