package com.hr_management.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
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

import com.hr_management.DTO.PageResponse;
import com.hr_management.DTO.PayrollRunResponse;
import com.hr_management.DTO.PayslipResponse;
import com.hr_management.ENUM.EmployeeStatus;
import com.hr_management.ENUM.LeaveStatus;
import com.hr_management.ENUM.LeaveType;
import com.hr_management.Entity.Employee;
import com.hr_management.Entity.Holiday;
import com.hr_management.Entity.LeaveRequest;
import com.hr_management.Entity.Payslip;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.HolidayRepository;
import com.hr_management.Repository.LeaveRequestRepository;
import com.hr_management.Repository.PayslipRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class PayrollService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final PayslipRepository payslipRepo;
    private final EmployeeRepository employeeRepo;
    private final LeaveRequestRepository leaveRepo;
    private final HolidayRepository holidayRepo;
    private final PayrollCalculator calculator;
    private final PayslipPdfGenerator pdfGenerator;

    public PayrollRunResponse run(int year, int month, String runBy) {
        YearMonth ym = YearMonth.of(year, month);
        if (ym.isAfter(YearMonth.now(ZONE))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot run payroll for a future month");
        }
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        Set<LocalDate> holidays = holidaysBetween(start, end);
        int workingDays = countWorkingDays(start, end, holidays);

        List<PayslipResponse> created = new ArrayList<>();
        BigDecimal totalNet = BigDecimal.ZERO;
        int skipped = 0;

        for (Employee e : employeeRepo.findAll()) {
            if (e.getStatus() != EmployeeStatus.ACTIVE || e.getJoiningDate().isAfter(end)) {
                continue;
            }
            if (payslipRepo.existsByEmployee_IdAndPayYearAndPayMonth(e.getId(), year, month)) {
                skipped++;
                continue;
            }
            int unpaid = Math.min(unpaidDays(e, start, end, holidays), workingDays);
            PayrollCalculator.Result r = calculator.calculate(e.getSalary(), workingDays, unpaid);

            Payslip saved = payslipRepo.save(Payslip.builder()
                    .employee(e)
                    .payYear(year)
                    .payMonth(month)
                    .workingDays(workingDays)
                    .unpaidDays(unpaid)
                    .grossSalary(e.getSalary())
                    .basic(r.basic())
                    .hra(r.hra())
                    .allowances(r.allowances())
                    .earnedGross(r.earnedGross())
                    .lopDeduction(r.lopDeduction())
                    .providentFund(r.providentFund())
                    .professionalTax(r.professionalTax())
                    .incomeTax(r.incomeTax())
                    .netSalary(r.netSalary())
                    .generatedAt(LocalDateTime.now(ZONE))
                    .generatedBy(runBy)
                    .build());
            created.add(toResponse(saved));
            totalNet = totalNet.add(saved.getNetSalary());
        }
        return new PayrollRunResponse(year, month, created.size(), skipped, totalNet, created);
    }

    @Transactional(readOnly = true)
    public PageResponse<PayslipResponse> list(Integer year, Integer month, int page, int size) {
        YearMonth ym = resolve(year, month);
        Page<Payslip> result = payslipRepo.findByPayYearAndPayMonth(
                ym.getYear(), ym.getMonthValue(), PageRequest.of(Math.max(page, 0), clamp(size), Sort.by("id")));
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public PageResponse<PayslipResponse> mine(String email, Integer year, int page, int size) {
        Employee e = employeeOf(email);
        PageRequest pr = PageRequest.of(Math.max(page, 0), clamp(size),
                Sort.by(Sort.Direction.DESC, "payYear", "payMonth"));
        Page<Payslip> result = (year == null)
                ? payslipRepo.findByEmployee_Id(e.getId(), pr)
                : payslipRepo.findByEmployee_IdAndPayYear(e.getId(), year, pr);
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public PayslipResponse get(Long id, String email, boolean payrollAdmin) {
        return toResponse(accessible(id, email, payrollAdmin));
    }

    @Transactional(readOnly = true)
    public byte[] pdf(Long id, String email, boolean payrollAdmin) {
        return pdfGenerator.generate(accessible(id, email, payrollAdmin));
    }

    @Transactional(readOnly = true)
    public String exportCsv(Integer year, Integer month) {
        YearMonth ym = resolve(year, month);
        StringBuilder sb = new StringBuilder(
                "Employee ID,Name,Department,Working Days,Unpaid Days,Monthly Gross,Earned Gross,"
                        + "Provident Fund,Professional Tax,Income Tax,Net Salary\n");
        for (Payslip p : payslipRepo.findByPayYearAndPayMonthOrderByEmployee_FirstName(
                ym.getYear(), ym.getMonthValue())) {
            Employee e = p.getEmployee();
            sb.append(e.getId()).append(',')
                    .append(csv(e.getFirstName() + " " + e.getLastName())).append(',')
                    .append(csv(e.getDepartment().getName())).append(',')
                    .append(p.getWorkingDays()).append(',')
                    .append(p.getUnpaidDays()).append(',')
                    .append(p.getGrossSalary()).append(',')
                    .append(p.getEarnedGross()).append(',')
                    .append(p.getProvidentFund()).append(',')
                    .append(p.getProfessionalTax()).append(',')
                    .append(p.getIncomeTax()).append(',')
                    .append(p.getNetSalary()).append('\n');
        }
        return sb.toString();
    }

    // Working days not paid: days before the joining date, plus approved unpaid leave in the month.
    private int unpaidDays(Employee e, LocalDate start, LocalDate end, Set<LocalDate> holidays) {
        int unpaid = 0;
        LocalDate from = start;
        if (e.getJoiningDate().isAfter(start)) {
            unpaid += countWorkingDays(start, e.getJoiningDate().minusDays(1), holidays);
            from = e.getJoiningDate();
        }
        List<LeaveRequest> leaves = leaveRepo
                .findByEmployee_IdAndLeaveTypeAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        e.getId(), LeaveType.UNPAID, LeaveStatus.APPROVED, end, from);
        for (LeaveRequest l : leaves) {
            LocalDate s = l.getStartDate().isAfter(from) ? l.getStartDate() : from;
            LocalDate t = l.getEndDate().isBefore(end) ? l.getEndDate() : end;
            unpaid += countWorkingDays(s, t, holidays);
        }
        return unpaid;
    }

    private int countWorkingDays(LocalDate start, LocalDate end, Set<LocalDate> holidays) {
        int count = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            boolean weekend = d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
            if (!weekend && !holidays.contains(d)) {
                count++;
            }
        }
        return count;
    }

    private Set<LocalDate> holidaysBetween(LocalDate start, LocalDate end) {
        return holidayRepo.findByHolidayDateBetweenOrderByHolidayDate(start, end).stream()
                .map(Holiday::getHolidayDate)
                .collect(Collectors.toSet());
    }

    private Payslip accessible(Long id, String email, boolean payrollAdmin) {
        Payslip p = payslipRepo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payslip not found"));
        boolean owner = p.getEmployee().getUserAuth().getUserEmail().equalsIgnoreCase(email);
        if (!owner && !payrollAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own payslip");
        }
        return p;
    }

    private YearMonth resolve(Integer year, Integer month) {
        YearMonth now = YearMonth.now(ZONE);
        int y = (year != null) ? year : now.getYear();
        int m = (month != null) ? month : now.getMonthValue();
        if (m < 1 || m > 12 || y < 2000 || y > 2100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid year or month");
        }
        return YearMonth.of(y, m);
    }

    private int clamp(int size) {
        return Math.min(Math.max(size, 1), 100);
    }

    private Employee employeeOf(String email) {
        return employeeRepo.findByUserAuth_UserEmail(email).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No employee profile is linked to this account"));
    }

    // Stops spreadsheet formula injection when a name starts with = + - or @
    private String csv(String v) {
        String safe = (!v.isEmpty() && "=+-@".indexOf(v.charAt(0)) >= 0) ? "'" + v : v;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private PageResponse<PayslipResponse> toPage(Page<Payslip> p) {
        return new PageResponse<>(
                p.getContent().stream().map(this::toResponse).toList(),
                p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }

    private PayslipResponse toResponse(Payslip p) {
        Employee e = p.getEmployee();
        BigDecimal deductions = p.getProvidentFund().add(p.getProfessionalTax()).add(p.getIncomeTax());
        return new PayslipResponse(
                p.getId(), e.getId(), e.getFirstName() + " " + e.getLastName(),
                e.getDesignation(), e.getDepartment().getName(),
                p.getPayYear(), p.getPayMonth(), p.getWorkingDays(), p.getUnpaidDays(),
                p.getGrossSalary(), p.getBasic(), p.getHra(), p.getAllowances(),
                p.getEarnedGross(), p.getLopDeduction(), p.getProvidentFund(),
                p.getProfessionalTax(), p.getIncomeTax(), deductions, p.getNetSalary(),
                p.getGeneratedAt(), p.getGeneratedBy());
    }
}