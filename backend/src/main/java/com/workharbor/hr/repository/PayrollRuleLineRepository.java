package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.PayrollRuleLineEntity;
import java.util.List;
import java.util.Optional;

public interface PayrollRuleLineRepository extends JdbcRepository<PayrollRuleLineEntity> {
    List<PayrollRuleLineEntity> findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(String companyId, String runItemId);
    List<PayrollRuleLineEntity> findAllByCompanyIdAndRunIdAndEmployeeIdOrderByCreatedAtAsc(String companyId, String runId, String employeeId);
    Optional<PayrollRuleLineEntity> findByIdAndCompanyIdAndRunIdAndEmployeeId(String id, String companyId, String runId, String employeeId);
    Optional<PayrollRuleLineEntity> findByIdAndCompanyId(String id, String companyId);
}
