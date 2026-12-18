package com.hr_management.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.hr_management.DTO.AttendanceResponse;
import com.hr_management.DTO.AttendanceSummaryResponse;
import com.hr_management.DTO.PageResponse;
import com.hr_management.ENUM.AttendanceStatus;
import com.hr_management.ENUM.EmployeeStatus;
import com.hr_management.Entity.Attendance;
import com.hr_management.Entity.Employee;
import com.hr_management.Repository.AttendanceRepository;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.HolidayRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AttendanceService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final LocalTime LATE_AFTER = LocalTime.of(9, 30);
    private static final long HALF_DAY_MINUTES = 240; // under 4 hours worked

    private final AttendanceRepository attendanceRepo;
    private final EmployeeRepository employeeRepo;
    private final HolidayRepository holidayRepo;

    public AttendanceResponse checkIn(String email) {
        Employee employee = employeeOf(email);
        if (employee.getStatus() != EmployeeStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only active employees can mark attendance");
        }
        LocalDateTime now = LocalDateTime.now(ZONE);
        LocalDate today = now.toLocalDate();

        if (attendanceRepo.existsByEmployeeAndAttendanceDate(employee, today)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already checked in today");
        }

        boolean holiday = holidayRepo.existsByHolidayDate(today);
        AttendanceStatus status = holiday
                ? AttendanceStatus.PRESENT
                : now.toLocalTime().isAfter(LATE_AFTER) ? AttendanceStatus.LATE : AttendanceStatus.PRESENT;

        Attendance saved = attendanceRepo.save(Attendance.builder()
                .employee(employee)
                .attendanceDate(today)
                .checkIn(now)
                .status(status)
                .method("BIOMETRIC_SIMULATED")
                .build());
        return toResponse(saved, holiday);
    }

    public AttendanceResponse checkOut(String email) {
        Employee employee = employeeOf(email);
        LocalDateTime now = LocalDateTime.now(ZONE);

        Attendance a = attendanceRepo.findByEmployeeAndAttendanceDate(employee, now.toLocalDate())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "You have not checked in today"));
        if (a.getCheckOut() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already checked out today");
        }

        long minutes = Duration.between(a.getCheckIn(), now).toMinutes();
        a.setCheckOut(now);
        a.setWorkedMinutes(minutes);
        boolean holiday = holidayRepo.existsByHolidayDate(now.toLocalDate());
        if (!holiday && minutes < HALF_DAY_MINUTES) {
            a.setStatus(AttendanceStatus.HALF_DAY);
        }
        return toResponse(attendanceRepo.save(a), holiday);
    }

    @Transactional(readOnly = true)
    public PageResponse<AttendanceResponse> myHistory(String email, LocalDate from, LocalDate to, int page, int size) {
        Employee employee = employeeOf(email);
        Page<Attendance> result = attendanceRepo.findByEmployee_IdAndAttendanceDateBetween(
                employee.getId(), start(from), end(to), pageable(page, size));
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<AttendanceResponse> history(Long employeeId, LocalDate from, LocalDate to, int page, int size) {
        Page<Attendance> result = (employeeId == null)
                ? attendanceRepo.findByAttendanceDateBetween(start(from), end(to), pageable(page, size))
                : attendanceRepo.findByEmployee_IdAndAttendanceDateBetween(
                        employeeId, start(from), end(to), pageable(page, size));
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse today() {
        LocalDate today = LocalDate.now(ZONE);
        List<Attendance> records = attendanceRepo.findByAttendanceDate(today);
        long totalActive = employeeRepo.countByStatusAndJoiningDateLessThanEqual(EmployeeStatus.ACTIVE, today);

        String holidayName = holidayRepo.findByHolidayDate(today).map(h -> h.getName()).orElse(null);
        boolean holiday = holidayName != null;

        return new AttendanceSummaryResponse(
                today, totalActive, records.size(),
                holiday ? 0 : count(records, AttendanceStatus.PRESENT),
                holiday ? 0 : count(records, AttendanceStatus.LATE),
                holiday ? 0 : count(records, AttendanceStatus.HALF_DAY),
                holiday ? 0 : Math.max(totalActive - records.size(), 0),
                holidayName,
                records.stream().map(record -> toResponse(record, holiday)).toList());
    }

    private long count(List<Attendance> list, AttendanceStatus s) {
        return list.stream().filter(a -> a.getStatus() == s).count();
    }

    private LocalDate start(LocalDate from) {
        return (from != null) ? from : LocalDate.now(ZONE).minusDays(30);
    }

    private LocalDate end(LocalDate to) {
        return (to != null) ? to : LocalDate.now(ZONE);
    }

    private PageRequest pageable(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "attendanceDate"));
    }

    private Employee employeeOf(String email) {
        return employeeRepo.findByUserAuth_UserEmail(email).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No employee profile is linked to this account"));
    }

    private PageResponse<AttendanceResponse> toPage(Page<Attendance> p) {
        Set<LocalDate> holidays;
        if (!p.isEmpty()) {
            LocalDate from = p.getContent().stream()
                    .map(Attendance::getAttendanceDate)
                    .min(LocalDate::compareTo)
                    .orElseThrow();
            LocalDate to = p.getContent().stream()
                    .map(Attendance::getAttendanceDate)
                    .max(LocalDate::compareTo)
                    .orElseThrow();
            holidays = holidayRepo.findByHolidayDateBetweenOrderByHolidayDate(from, to).stream()
                    .map(holiday -> holiday.getHolidayDate())
                    .collect(Collectors.toSet());
        } else {
            holidays = Set.of();
        }
        return new PageResponse<>(
                p.getContent().stream().map(record ->
                        toResponse(record, holidays.contains(record.getAttendanceDate()))).toList(),
                p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    private AttendanceResponse toResponse(Attendance a) {
        return toResponse(a, holidayRepo.existsByHolidayDate(a.getAttendanceDate()));
    }

    private AttendanceResponse toResponse(Attendance a, boolean holiday) {
        Employee e = a.getEmployee();
        return new AttendanceResponse(
                a.getId(), e.getId(), e.getFirstName() + " " + e.getLastName(),
                a.getAttendanceDate(), a.getCheckIn(), a.getCheckOut(),
                a.getWorkedMinutes(), holiday ? "HOLIDAY" : a.getStatus().name(), a.getMethod());
    }
}