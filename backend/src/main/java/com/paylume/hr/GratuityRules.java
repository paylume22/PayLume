package com.paylume.hr;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Central statutory assumptions for gratuity. Confirm each with a CA before production use. */
@Component
class GratuityRules {
    final int minimumCompanyEmployees;
    final int regularMinimumServiceYears;
    final int fixedTermMinimumServiceYears;
    final int roundUpAfterMonths;
    final BigDecimal maximumBenefitInr;

    GratuityRules(
            @Value("${paylume.gratuity.minimum-company-employees:10}") int minimumCompanyEmployees,
            @Value("${paylume.gratuity.regular-minimum-service-years:5}") int regularMinimumServiceYears,
            @Value("${paylume.gratuity.fixed-term-minimum-service-years:1}") int fixedTermMinimumServiceYears,
            @Value("${paylume.gratuity.round-up-after-months:6}") int roundUpAfterMonths,
            @Value("${paylume.gratuity.maximum-benefit-inr:2000000}") BigDecimal maximumBenefitInr) {
        this.minimumCompanyEmployees = minimumCompanyEmployees;
        this.regularMinimumServiceYears = regularMinimumServiceYears;
        this.fixedTermMinimumServiceYears = fixedTermMinimumServiceYears;
        this.roundUpAfterMonths = roundUpAfterMonths;
        this.maximumBenefitInr = maximumBenefitInr;
    }
}
