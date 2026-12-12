package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.EmployeeSalaryRevisionArrearEntity;
import java.util.List;

public interface EmployeeSalaryRevisionArrearRepository extends JdbcRepository<EmployeeSalaryRevisionArrearEntity> {
    List<EmployeeSalaryRevisionArrearEntity> findAllByCompanyIdAndEmployeeIdAndAppliedRunIdIsNullOrderByCreatedAtAsc(String companyId, String employeeId);
    List<EmployeeSalaryRevisionArrearEntity> findAllByCompanyIdAndRevisionIdOrderByCreatedAtAsc(String companyId, String revisionId);
}
