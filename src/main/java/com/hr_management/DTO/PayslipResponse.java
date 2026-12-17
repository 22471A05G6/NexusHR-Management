package com.hr_management.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PayslipResponse(
        Long id,
        Long employeeId,
        String employeeName,
        String designation,
        String department,
        int year,
        int month,
        int workingDays,
        int unpaidDays,
        BigDecimal grossSalary,
        BigDecimal basic,
        BigDecimal hra,
        BigDecimal allowances,
        BigDecimal earnedGross,
        BigDecimal lopDeduction,
        BigDecimal providentFund,
        BigDecimal professionalTax,
        BigDecimal incomeTax,
        BigDecimal totalDeductions,
        BigDecimal netSalary,
        LocalDateTime generatedAt,
        String generatedBy
) {}