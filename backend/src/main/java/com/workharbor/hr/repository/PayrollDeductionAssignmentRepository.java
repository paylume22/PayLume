package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.PayrollDeductionAssignmentEntity;
import java.util.List;
import java.util.Optional;

public interface PayrollDeductionAssignmentRepository extends JdbcRepository<PayrollDeductionAssignmentEntity> {
    List<PayrollDeductionAssignmentEntity> findAllByCompanyIdAndRuleId(String companyId, String ruleId);
    Optional<PayrollDeductionAssignmentEntity> findByCompanyIdAndRuleIdAndEmployeeId(String companyId, String ruleId, String employeeId);
    List<PayrollDeductionAssignmentEntity> findAllByCompanyIdAndRuleIdIn(String companyId, List<String> ruleIds);
}
