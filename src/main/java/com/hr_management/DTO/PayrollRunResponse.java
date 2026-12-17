package com.hr_management.DTO;

import java.math.BigDecimal;
import java.util.List;

public record PayrollRunResponse(
        int year,
        int month,
        int generated,
        int skipped,
        BigDecimal totalNetPaid,
        List<PayslipResponse> payslips
) {}