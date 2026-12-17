package com.hr_management.DTO;

import java.math.BigDecimal;
import java.util.List;

public record ScorecardResponse(
        Long employeeId,
        String employeeName,
        String latestPeriod,
        BigDecimal latestScore,
        BigDecimal averageScore,
        long completedReviews,
        String trend,
        List<TrendPoint> history
) {}