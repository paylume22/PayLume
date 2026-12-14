package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.PayrollDeductionRuleEntity;
import java.util.List;
import java.util.Optional;

public interface PayrollDeductionRuleRepository extends JdbcRepository<PayrollDeductionRuleEntity> {
    List<PayrollDeductionRuleEntity> findAllByCompanyIdOrderByCreatedAtDesc(String companyId);
    List<PayrollDeductionRuleEntity> findAllByCompanyIdAndActiveTrue(String companyId);
    List<PayrollDeductionRuleEntity> findAllByCompanyIdAndNameIgnoreCaseAndActiveTrue(String companyId, String name);
    Optional<PayrollDeductionRuleEntity> findByIdAndCompanyId(String id, String companyId);
}
