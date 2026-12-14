package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollStatutoryLineEntity;
import com.paylume.hr.persistence.JdbcRepository;
import java.util.List;
import java.util.Optional;

public interface PayrollStatutoryLineRepository extends JdbcRepository<PayrollStatutoryLineEntity> {
    List<PayrollStatutoryLineEntity> findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(String companyId, String runItemId);
    List<PayrollStatutoryLineEntity> findAllByCompanyIdAndRunIdAndStatutoryCodeInOrderByEmployeeNameAsc(String companyId, String runId, List<String> codes);
    List<PayrollStatutoryLineEntity> findAllByCompanyIdAndEmployeeIdAndStatutoryCodeInOrderByCreatedAtAsc(String companyId, String employeeId, List<String> codes);
    Optional<PayrollStatutoryLineEntity> findByIdAndCompanyIdAndRunIdAndEmployeeId(String id, String companyId, String runId, String employeeId);
}
