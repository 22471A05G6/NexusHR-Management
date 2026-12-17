package com.hr_management.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Component;

@Component
public class PayrollCalculator {

    public record Result(
            BigDecimal basic,
            BigDecimal hra,
            BigDecimal allowances,
            BigDecimal earnedGross,
            BigDecimal lopDeduction,
            BigDecimal providentFund,
            BigDecimal professionalTax,
            BigDecimal incomeTax,
            BigDecimal netSalary) {}

    private static final BigDecimal BASIC_PCT = new BigDecimal("0.50");
    private static final BigDecimal HRA_PCT = new BigDecimal("0.20");
    private static final BigDecimal PF_RATE = new BigDecimal("0.12");
    private static final BigDecimal PT_AMOUNT = new BigDecimal("200.00");
    private static final BigDecimal PT_THRESHOLD = new BigDecimal("15000");
    private static final BigDecimal STANDARD_DEDUCTION = new BigDecimal("75000");
    private static final BigDecimal REBATE_LIMIT = new BigDecimal("1200000");
    private static final BigDecimal CESS = new BigDecimal("0.04");

    // New-regime style slabs: income above each limit is taxed at the matching rate.
    private static final long[] LIMITS = {400_000, 800_000, 1_200_000, 1_600_000, 2_000_000, 2_400_000};
    private static final String[] RATES = {"0.05", "0.10", "0.15", "0.20", "0.25", "0.30"};

    public Result calculate(BigDecimal monthlyGross, int workingDays, int unpaidDays) {
        BigDecimal factor = BigDecimal.ONE;
        if (workingDays > 0) {
            int paidDays = Math.max(workingDays - unpaidDays, 0);
            factor = BigDecimal.valueOf(paidDays)
                    .divide(BigDecimal.valueOf(workingDays), 10, RoundingMode.HALF_UP);
        }

        BigDecimal basic = money(monthlyGross.multiply(BASIC_PCT).multiply(factor));
        BigDecimal hra = money(monthlyGross.multiply(HRA_PCT).multiply(factor));
        BigDecimal earnedGross = money(monthlyGross.multiply(factor));
        BigDecimal allowances = earnedGross.subtract(basic).subtract(hra); // absorbs rounding
        BigDecimal lop = money(monthlyGross).subtract(earnedGross);

        BigDecimal pf = money(basic.multiply(PF_RATE));
        BigDecimal pt = earnedGross.compareTo(PT_THRESHOLD) > 0 ? PT_AMOUNT : money(BigDecimal.ZERO);

        BigDecimal available = earnedGross.subtract(pf).subtract(pt).max(BigDecimal.ZERO);
        BigDecimal tds = monthlyIncomeTax(monthlyGross).min(available);

        BigDecimal net = earnedGross.subtract(pf).subtract(pt).subtract(tds);
        return new Result(basic, hra, allowances, earnedGross, lop, pf, pt, tds, money(net));
    }

    // Tax is projected on the full monthly gross, so one unpaid day does not change the TDS.
    public BigDecimal monthlyIncomeTax(BigDecimal monthlyGross) {
        BigDecimal annualTaxable = monthlyGross.multiply(BigDecimal.valueOf(12))
                .subtract(STANDARD_DEDUCTION).max(BigDecimal.ZERO);
        return money(annualTax(annualTaxable).divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP));
    }

    public BigDecimal annualTax(BigDecimal taxable) {
        if (taxable.compareTo(REBATE_LIMIT) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal tax = BigDecimal.ZERO;
        for (int i = 0; i < LIMITS.length; i++) {
            BigDecimal lower = BigDecimal.valueOf(LIMITS[i]);
            if (taxable.compareTo(lower) <= 0) {
                break;
            }
            BigDecimal upper = (i < LIMITS.length - 1) ? BigDecimal.valueOf(LIMITS[i + 1]) : taxable;
            BigDecimal slice = taxable.min(upper).subtract(lower);
            tax = tax.add(slice.multiply(new BigDecimal(RATES[i])));
        }
        return tax.multiply(BigDecimal.ONE.add(CESS));
    }

    private BigDecimal money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}