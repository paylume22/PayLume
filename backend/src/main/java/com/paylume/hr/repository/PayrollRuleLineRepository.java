package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollRuleLineEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollRuleLineRepository extends JpaRepository<PayrollRuleLineEntity, String> {
    List<PayrollRuleLineEntity> findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(String companyId, String runItemId);
    List<PayrollRuleLineEntity> findAllByCompanyIdAndRunIdAndEmployeeIdOrderByCreatedAtAsc(String companyId, String runId, String employeeId);
    Optional<PayrollRuleLineEntity> findByIdAndCompanyIdAndRunIdAndEmployeeId(String id, String companyId, String runId, String employeeId);
    Optional<PayrollRuleLineEntity> findByIdAndCompanyId(String id, String companyId);
}
