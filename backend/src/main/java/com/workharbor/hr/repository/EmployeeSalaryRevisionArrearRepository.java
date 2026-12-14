package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.EmployeeSalaryRevisionArrearEntity;
import java.util.List;

public interface EmployeeSalaryRevisionArrearRepository extends JdbcRepository<EmployeeSalaryRevisionArrearEntity> {
    List<EmployeeSalaryRevisionArrearEntity> findAllByCompanyIdAndEmployeeIdAndAppliedRunIdIsNullOrderByCreatedAtAsc(String companyId, String employeeId);
    List<EmployeeSalaryRevisionArrearEntity> findAllByCompanyIdAndRevisionIdOrderByCreatedAtAsc(String companyId, String revisionId);
}
