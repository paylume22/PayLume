package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollDeductionAssignmentEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollDeductionAssignmentRepository extends JpaRepository<PayrollDeductionAssignmentEntity, String> {
    List<PayrollDeductionAssignmentEntity> findAllByCompanyIdAndRuleId(String companyId, String ruleId);
    Optional<PayrollDeductionAssignmentEntity> findByCompanyIdAndRuleIdAndEmployeeId(String companyId, String ruleId, String employeeId);
    List<PayrollDeductionAssignmentEntity> findAllByCompanyIdAndRuleIdIn(String companyId, List<String> ruleIds);
}
