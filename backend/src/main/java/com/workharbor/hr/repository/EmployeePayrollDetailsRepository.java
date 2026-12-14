package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.EmployeePayrollDetailsEntity;
import java.util.Optional;

public interface EmployeePayrollDetailsRepository extends JdbcRepository<EmployeePayrollDetailsEntity> {
    Optional<EmployeePayrollDetailsEntity> findByCompanyIdAndEmployeeId(String companyId, String employeeId);
}
