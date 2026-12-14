package com.workharbor.hr;

import java.math.BigDecimal;

/** Central place for statutory preset defaults; confirm rates and thresholds with a CA. */
final class StatutoryPayrollRules {
    static final BigDecimal ESI_EMPLOYEE_RATE = new BigDecimal("0.75");
    static final BigDecimal ESI_EMPLOYER_RATE = new BigDecimal("3.25");
    static final BigDecimal ESI_MONTHLY_WAGE_CEILING = new BigDecimal("21000.00");
    static final BigDecimal ESI_DISABLED_PERSON_WAGE_CEILING = new BigDecimal("25000.00");
    static final BigDecimal ESI_DAILY_WAGE_EXEMPTION = new BigDecimal("176.00");
    // ESI Central Rule 1(1B)(a) uses 26 for monthly-rated employees; confirm with CA if the rule changes.
    static final int ESI_MONTHLY_RATED_DAYS = 26;
    static final BigDecimal PF_EMPLOYEE_RATE = new BigDecimal("12.00");
    static final BigDecimal PF_EMPLOYER_RATE = new BigDecimal("12.00");
    static final BigDecimal PF_EPS_RATE = new BigDecimal("8.33");
    static final BigDecimal PF_EDLI_RATE = new BigDecimal("0.50");
    static final BigDecimal PF_ADMIN_RATE = new BigDecimal("0.50");
    static final String DEFAULT_ROUNDING_MODE = "CEILING_RUPEE";
    static final String ESI_EMPLOYEE = "ESI_EMPLOYEE";
    static final String ESI_EMPLOYER = "ESI_EMPLOYER";
    static final String ROUND_HALF_UP_2_DECIMALS = "HALF_UP_2_DECIMALS";
    static final String ROUND_CEILING_RUPEE = "CEILING_RUPEE";

    private StatutoryPayrollRules() {}

    static BigDecimal rate(String code) {
        if (code == null) return null;
        return switch (code) {
            case ESI_EMPLOYEE -> ESI_EMPLOYEE_RATE;
            case ESI_EMPLOYER -> ESI_EMPLOYER_RATE;
            default -> null;
        };
    }
}
