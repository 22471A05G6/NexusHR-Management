package com.hr_management.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.hr_management.Entity.Attendance;
import com.hr_management.Entity.Employee;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    boolean existsByEmployeeAndAttendanceDate(Employee employee, LocalDate date);

    Optional<Attendance> findByEmployeeAndAttendanceDate(Employee employee, LocalDate date);

    Page<Attendance> findByEmployee_IdAndAttendanceDateBetween(
            Long employeeId, LocalDate from, LocalDate to, Pageable pageable);

    Page<Attendance> findByAttendanceDateBetween(LocalDate from, LocalDate to, Pageable pageable);

    List<Attendance> findByAttendanceDate(LocalDate date);
}