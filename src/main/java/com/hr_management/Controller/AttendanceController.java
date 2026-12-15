package com.hr_management.Controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.hr_management.DTO.AttendanceResponse;
import com.hr_management.DTO.AttendanceSummaryResponse;
import com.hr_management.DTO.PageResponse;
import com.hr_management.Service.AttendanceService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService service;

    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('MARK_ATTENDANCE')")
    public AttendanceResponse checkIn(Authentication auth) {
        return service.checkIn(auth.getName());
    }

    @PostMapping("/check-out")
    @PreAuthorize("hasAuthority('MARK_ATTENDANCE')")
    public AttendanceResponse checkOut(Authentication auth) {
        return service.checkOut(auth.getName());
    }

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('VIEW_ATTENDANCE')")
    public PageResponse<AttendanceResponse> mine(
            Authentication auth,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.myHistory(auth.getName(), from, to, page, size);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('VIEW_ALL_ATTENDANCE')")
    public PageResponse<AttendanceResponse> all(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.history(employeeId, from, to, page, size);
    }

    @GetMapping("/today")
    @PreAuthorize("hasAuthority('VIEW_ALL_ATTENDANCE')")
    public AttendanceSummaryResponse today() {
        return service.today();
    }
}