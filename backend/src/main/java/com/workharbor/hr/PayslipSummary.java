package com.workharbor.hr;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

record PayslipSummary(String currency, int paidMonths, BigDecimal grossPay, BigDecimal deductions,
                      BigDecimal adjustments, BigDecimal netPay) {

    static List<PayslipSummary> through(List<PayrollService.Payslip> slips, YearMonth end) {
        // Payslips arrive newest revision first. Count each paid month once and keep currencies separate.
        var seen = new HashSet<Integer>();
        var totals = new TreeMap<String, PayslipSummary>();
        for (var slip : slips) {
            if (slip.periodYear() != end.getYear() || slip.periodMonth() > end.getMonthValue()
                    || !"PAID".equals(slip.runStatus()) || !seen.add(slip.periodMonth())) continue;
            BigDecimal namedDeductions = slip.deductionLines().stream().map(PayrollDeductionRulesService.LineView::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal deductions = slip.lopDeduction().add(slip.professionalTax()).add(slip.lwfEmployee())
                    .add(slip.recurringDeductions()).add(slip.taxWithheld()).add(slip.otherDeductions()).add(namedDeductions);
            BigDecimal adjustments = slip.adjustmentLines().stream().map(PayrollService.AdjustmentLine::impact)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totals.merge(slip.currency(), new PayslipSummary(slip.currency(), 1, slip.grossPay(), deductions,
                    adjustments, slip.netPay()), PayslipSummary::plus);
        }
        return List.copyOf(totals.values());
    }

    private PayslipSummary plus(PayslipSummary next) {
        return new PayslipSummary(currency, paidMonths + next.paidMonths, grossPay.add(next.grossPay),
                deductions.add(next.deductions), adjustments.add(next.adjustments), netPay.add(next.netPay));
    }
}
