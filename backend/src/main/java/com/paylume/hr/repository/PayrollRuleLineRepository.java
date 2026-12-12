package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.PayrollRuleLineEntity;
import java.util.List;
import java.util.Optional;

public interface PayrollRuleLineRepository extends JdbcRepository<PayrollRuleLineEntity> {
    List<PayrollRuleLineEntity> findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(String companyId, String runItemId);
    List<PayrollRuleLineEntity> findAllByCompanyIdAndRunIdAndEmployeeIdOrderByCreatedAtAsc(String companyId, String runId, String employeeId);
    Optional<PayrollRuleLineEntity> findByIdAndCompanyIdAndRunIdAndEmployeeId(String id, String companyId, String runId, String employeeId);
    Optional<PayrollRuleLineEntity> findByIdAndCompanyId(String id, String companyId);
}
