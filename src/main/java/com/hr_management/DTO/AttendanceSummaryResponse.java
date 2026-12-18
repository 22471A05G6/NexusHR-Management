package com.hr_management.DTO;

import java.time.LocalDate;
import java.util.List;

public record AttendanceSummaryResponse(
        LocalDate date,
        long totalActiveEmployees,
        long checkedIn,
        long present,
        long late,
        long halfDay,
        long notCheckedIn,
        String holidayName,
        List<AttendanceResponse> records
) {}