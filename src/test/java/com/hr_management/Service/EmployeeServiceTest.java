package com.hr_management.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.hr_management.DTO.EmployeeRequest;
import com.hr_management.DTO.EmployeeResponse;
import com.hr_management.ENUM.EmployeeStatus;
import com.hr_management.Entity.Department;
import com.hr_management.Entity.Employee;
import com.hr_management.Repository.DepartmentRepository;
import com.hr_management.Repository.EmployeeRepository;
import com.hr_management.Repository.UserAuthRepository;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    @Mock
    private EmployeeRepository employeeRepo;

    @Mock
    private DepartmentRepository departmentRepo;

    @Mock
    private UserAuthRepository userRepo;

    @Mock
    private PasswordEncoder encoder;

    private EmployeeService service;

    @BeforeEach
    void setUp() {
        service = new EmployeeService(employeeRepo, departmentRepo, userRepo, encoder);
        when(userRepo.existsByUserEmail("jaya@example.com")).thenReturn(false);
        when(encoder.encode("Password123")).thenReturn("encoded");
        when(departmentRepo.findById(1L))
                .thenReturn(Optional.of(Department.builder().id(1L).name("Testing").build()));
        when(employeeRepo.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void futureJoiningDateCreatesOnboardingPendingEmployee() {
        EmployeeResponse response = service.create(request(LocalDate.now(ZONE).plusDays(3)), false);

        assertEquals("ONBOARDING_PENDING", response.status());
    }

    @Test
    void joiningTodayCreatesActiveEmployee() {
        EmployeeResponse response = service.create(request(LocalDate.now(ZONE)), false);

        assertEquals(EmployeeStatus.ACTIVE.name(), response.status());
    }

    private EmployeeRequest request(LocalDate joiningDate) {
        return new EmployeeRequest(
                "Jaya", "Lakshmi", "jaya@example.com", "Password123",
                null, "QA Engineer", BigDecimal.valueOf(50000), joiningDate, 1L, null);
    }
}
