package com.hr_management.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReviewResponse(
        Long id,
        Long employeeId,
        String employeeName,
        String period,
        String status,
        BigDecimal finalScore,
        String summary,
        List<GoalResponse> goals,
        String reviewedBy,
        LocalDateTime createdAt,
        LocalDateTime completedAt,
        String completionNotes,
        LocalDateTime submittedAt
) {}