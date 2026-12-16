package com.hr_management.DTO;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record LeaveResponse(
        Long id,
        Long employeeId,
        String employeeName,
        String type,
        LocalDate startDate,
        LocalDate endDate,
        int days,
        String reason,
        String status,
        LocalDateTime appliedAt,
        String reviewedBy,
        LocalDateTime reviewedAt,
        String reviewComment
) {}