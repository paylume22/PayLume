package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.EmployeeAdvanceEntity;
import java.util.List;
import java.util.Optional;

public interface EmployeeAdvanceRepository extends JdbcRepository<EmployeeAdvanceEntity> {
    List<EmployeeAdvanceEntity> findAllByCompanyIdOrderByCreatedAtDesc(String companyId);
    List<EmployeeAdvanceEntity> findAllByCompanyIdAndStatusOrderByCreatedAtAsc(String companyId, String status);
    Optional<EmployeeAdvanceEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<EmployeeAdvanceEntity> findByCompanyIdAndPayrollRuleId(String companyId, String payrollRuleId);
}
