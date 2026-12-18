package com.hr_management.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hr_management.DTO.AttendanceResponse;
import com.hr_management.ENUM.AttendanceStatus;
import com.hr_management.ENUM.EmployeeStatus;
import com.hr_management.Entity.Attendance;
import com.hr_management.Entity.Employee;
import com.hr_management.Repository.AttendanceRepository;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.HolidayRepository;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    @Mock
    private AttendanceRepository attendanceRepo;

    @Mock
    private EmployeeRepository employeeRepo;

    @Mock
    private HolidayRepository holidayRepo;

    private AttendanceService service;
    private Employee employee;

    @BeforeEach
    void setUp() {
        service = new AttendanceService(attendanceRepo, employeeRepo, holidayRepo);
        employee = Employee.builder()
                .id(1L)
                .firstName("Ravi")
                .lastName("Kumar")
                .status(EmployeeStatus.ACTIVE)
                .build();
        when(employeeRepo.findByUserAuth_UserEmail("ravi@example.com")).thenReturn(Optional.of(employee));
        when(attendanceRepo.save(any(Attendance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void checkInOnHolidayIsNotMarkedLate() {
        LocalDate today = LocalDate.now(ZONE);
        when(attendanceRepo.existsByEmployeeAndAttendanceDate(eq(employee), eq(today))).thenReturn(false);
        when(holidayRepo.existsByHolidayDate(today)).thenReturn(true);

        AttendanceResponse response = service.checkIn("ravi@example.com");
        ArgumentCaptor<Attendance> savedAttendance = ArgumentCaptor.forClass(Attendance.class);
        verify(attendanceRepo).save(savedAttendance.capture());

        assertEquals("HOLIDAY", response.status());
        assertEquals(today, response.date());
        assertEquals(AttendanceStatus.PRESENT, savedAttendance.getValue().getStatus());
    }

    @Test
    void existingLateCheckInOnHolidayIsCorrectedAfterCheckOut() {
        LocalDateTime now = LocalDateTime.now(ZONE);
        Attendance attendance = Attendance.builder()
                .id(1L)
                .employee(employee)
                .attendanceDate(now.toLocalDate())
                .checkIn(now.minusHours(1))
                .status(AttendanceStatus.LATE)
                .method("BIOMETRIC_SIMULATED")
                .build();
        when(attendanceRepo.findByEmployeeAndAttendanceDate(eq(employee), eq(now.toLocalDate())))
                .thenReturn(Optional.of(attendance));
        when(holidayRepo.existsByHolidayDate(now.toLocalDate())).thenReturn(true);

        AttendanceResponse response = service.checkOut("ravi@example.com");

        assertEquals("HOLIDAY", response.status());
    }
}
