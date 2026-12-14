package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.PayrollRunItemEntity;
import java.util.List;
import java.util.Optional;

public interface PayrollRunItemRepository extends JdbcRepository<PayrollRunItemEntity> {
    List<PayrollRunItemEntity> findAllByCompanyIdAndRunIdOrderByEmployeeNameAsc(String companyId, String runId);
    List<PayrollRunItemEntity> findAllByCompanyIdAndRunId(String companyId, String runId);
    Optional<PayrollRunItemEntity> findByCompanyIdAndRunIdAndEmployeeId(String companyId, String runId, String employeeId);
    Optional<PayrollRunItemEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<PayrollRunItemEntity> findByIdAndCompanyIdAndEmployeeId(String id, String companyId, String employeeId);
}
