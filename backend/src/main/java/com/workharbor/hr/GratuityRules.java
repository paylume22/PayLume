package com.workharbor.hr;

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
            @Value("${workharbor.gratuity.minimum-company-employees:10}") int minimumCompanyEmployees,
            @Value("${workharbor.gratuity.regular-minimum-service-years:5}") int regularMinimumServiceYears,
            @Value("${workharbor.gratuity.fixed-term-minimum-service-years:1}") int fixedTermMinimumServiceYears,
            @Value("${workharbor.gratuity.round-up-after-months:6}") int roundUpAfterMonths,
            @Value("${workharbor.gratuity.maximum-benefit-inr:2000000}") BigDecimal maximumBenefitInr) {
        this.minimumCompanyEmployees = minimumCompanyEmployees;
        this.regularMinimumServiceYears = regularMinimumServiceYears;
        this.fixedTermMinimumServiceYears = fixedTermMinimumServiceYears;
        this.roundUpAfterMonths = roundUpAfterMonths;
        this.maximumBenefitInr = maximumBenefitInr;
    }
}
