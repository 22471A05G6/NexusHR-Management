package com.hr_management.Repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.hr_management.Entity.Payslip;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {

    boolean existsByEmployee_IdAndPayYearAndPayMonth(Long employeeId, int year, int month);

    Page<Payslip> findByPayYearAndPayMonth(int year, int month, Pageable pageable);

    List<Payslip> findByPayYearAndPayMonthOrderByEmployee_FirstName(int year, int month);

    Page<Payslip> findByEmployee_Id(Long employeeId, Pageable pageable);

    Page<Payslip> findByEmployee_IdAndPayYear(Long employeeId, int year, Pageable pageable);
}