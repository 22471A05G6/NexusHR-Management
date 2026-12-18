package com.hr_management.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.hr_management.DTO.LeaveApplyRequest;
import com.hr_management.DTO.LeaveBalanceItem;
import com.hr_management.DTO.LeaveBalanceResponse;
import com.hr_management.DTO.LeaveResponse;
import com.hr_management.DTO.PageResponse;
import com.hr_management.ENUM.EmployeeStatus;
import com.hr_management.ENUM.LeaveStatus;
import com.hr_management.ENUM.LeaveType;
import com.hr_management.ENUM.Role;
import com.hr_management.Entity.Employee;
import com.hr_management.Entity.Holiday;
import com.hr_management.Entity.LeaveRequest;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.HolidayRepository;
import com.hr_management.Repository.LeaveRequestRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class LeaveService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final List<LeaveStatus> ACTIVE = List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED);

    // Yearly entitlement in days. UNPAID has no limit, so it is not listed here.
    private static final Map<LeaveType, Integer> ENTITLEMENT = new EnumMap<>(Map.of(
            LeaveType.ANNUAL, 18,
            LeaveType.SICK, 10,
            LeaveType.CASUAL, 7));

    private final LeaveRequestRepository leaveRepo;
    private final EmployeeRepository employeeRepo;
    private final HolidayRepository holidayRepo;
    private final NotificationService notificationService;

    public LeaveResponse apply(String email, LeaveApplyRequest req) {
        Employee employee = employeeOf(email);
        if (employee.getStatus() != EmployeeStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only active employees can apply for leave");
        }
        if (req.endDate().isBefore(req.startDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date cannot be before start date");
        }
        if (req.startDate().isBefore(LocalDate.now(ZONE))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot apply for leave in the past");
        }
        if (req.startDate().getYear() != req.endDate().getYear()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Leave cannot span two calendar years. Please split it into two requests");
        }

        int days = workingDays(req.startDate(), req.endDate());
        if (days == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The selected dates contain no working days (weekends and holidays are excluded)");
        }

        if (leaveRepo.countOverlapping(employee.getId(), ACTIVE, req.startDate(), req.endDate()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already have a pending or approved leave in these dates");
        }

        Integer entitled = ENTITLEMENT.get(req.type());
        if (entitled != null) {
            int year = req.startDate().getYear();
            long used = leaveRepo.sumDays(employee.getId(), req.type(), ACTIVE,
                    LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
            long remaining = entitled - used;
            if (days > remaining) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Insufficient " + req.type() + " leave balance: " + remaining
                                + " day(s) remaining, " + days + " requested");
            }
        }

        LeaveRequest saved = leaveRepo.save(LeaveRequest.builder()
                .employee(employee)
                .leaveType(req.type())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .leaveDays(days)
                .reason(req.reason())
                .status(LeaveStatus.PENDING)
                .createdAt(LocalDateTime.now(ZONE))
                .build());
        notificationService.notifyRoles(List.of(Role.HR, Role.ADMIN), email,
                "Leave request submitted", employee.getFirstName() + " " + employee.getLastName()
                        + " requested " + days + " day(s) of " + req.type() + " leave.",
                "LEAVE_REQUEST", "/leaves");
        return toResponse(saved);
    }

    public LeaveResponse cancel(Long id, String email) {
        LeaveRequest leave = getOrThrow(id);
        if (!leave.getEmployee().getUserAuth().getUserEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own leave requests");
        }
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending requests can be cancelled");
        }
        leave.setStatus(LeaveStatus.CANCELLED);
        return toResponse(leaveRepo.save(leave));
    }

    public LeaveResponse review(Long id, String reviewerEmail, boolean approve, String comment) {
        LeaveRequest leave = getOrThrow(id);
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This request is already " + leave.getStatus());
        }
        if (leave.getEmployee().getUserAuth().getUserEmail().equalsIgnoreCase(reviewerEmail)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot review your own leave request");
        }
        leave.setStatus(approve ? LeaveStatus.APPROVED : LeaveStatus.REJECTED);
        leave.setReviewedBy(reviewerEmail);
        leave.setReviewedAt(LocalDateTime.now(ZONE));
        leave.setReviewComment(comment);
        LeaveRequest saved = leaveRepo.save(leave);
        notificationService.notifyEmail(leave.getEmployee().getUserAuth().getUserEmail(),
                approve ? "Leave request approved" : "Leave request declined",
                "Your " + leave.getLeaveType() + " leave request was "
                        + (approve ? "approved." : "declined."),
                "LEAVE_DECISION", "/leaves");
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<LeaveResponse> myLeaves(String email, LeaveStatus status, int page, int size) {
        Employee employee = employeeOf(email);
        Page<LeaveRequest> result = (status == null)
                ? leaveRepo.findByEmployee_Id(employee.getId(), pageable(page, size))
                : leaveRepo.findByEmployee_IdAndStatus(employee.getId(), status, pageable(page, size));
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<LeaveResponse> allLeaves(LeaveStatus status, int page, int size) {
        Page<LeaveRequest> result = (status == null)
                ? leaveRepo.findAll(pageable(page, size))
                : leaveRepo.findByStatus(status, pageable(page, size));
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public LeaveBalanceResponse balance(String email, Integer year) {
        Employee employee = employeeOf(email);
        int y = (year != null) ? year : LocalDate.now(ZONE).getYear();
        LocalDate from = LocalDate.of(y, 1, 1);
        LocalDate to = LocalDate.of(y, 12, 31);

        List<LeaveBalanceItem> items = ENTITLEMENT.entrySet().stream().map(e -> {
            long approved = leaveRepo.sumDays(employee.getId(), e.getKey(), List.of(LeaveStatus.APPROVED), from, to);
            long pending = leaveRepo.sumDays(employee.getId(), e.getKey(), List.of(LeaveStatus.PENDING), from, to);
            return new LeaveBalanceItem(e.getKey().name(), e.getValue(), approved, pending,
                    e.getValue() - approved - pending);
        }).toList();
        return new LeaveBalanceResponse(y, items);
    }

    // Counts Monday to Friday between the two dates (inclusive), skipping public holidays.
    private int workingDays(LocalDate start, LocalDate end) {
        Set<LocalDate> holidays = holidayRepo
                .findByHolidayDateBetweenOrderByHolidayDate(start, end).stream()
                .map(Holiday::getHolidayDate)
                .collect(Collectors.toSet());
        int count = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            boolean weekend = d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
            if (!weekend && !holidays.contains(d)) {
                count++;
            }
        }
        return count;
    }

    private PageRequest pageable(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Employee employeeOf(String email) {
        return employeeRepo.findByUserAuth_UserEmail(email).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No employee profile is linked to this account"));
    }

    private LeaveRequest getOrThrow(Long id) {
        return leaveRepo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Leave request not found"));
    }

    private PageResponse<LeaveResponse> toPage(Page<LeaveRequest> p) {
        return new PageResponse<>(
                p.getContent().stream().map(this::toResponse).toList(),
                p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    private LeaveResponse toResponse(LeaveRequest l) {
        Employee e = l.getEmployee();
        return new LeaveResponse(
                l.getId(), e.getId(), e.getFirstName() + " " + e.getLastName(),
                l.getLeaveType().name(), l.getStartDate(), l.getEndDate(), l.getLeaveDays(),
                l.getReason(), l.getStatus().name(), l.getCreatedAt(),
                l.getReviewedBy(), l.getReviewedAt(), l.getReviewComment());
    }
}