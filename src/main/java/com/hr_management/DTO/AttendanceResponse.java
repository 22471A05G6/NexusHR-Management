package com.hr_management.DTO;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record AttendanceResponse(
        Long id,
        Long employeeId,
        String employeeName,
        LocalDate date,
        LocalDateTime checkIn,
        LocalDateTime checkOut,
        Long workedMinutes,
        String status,
        String method
) {}