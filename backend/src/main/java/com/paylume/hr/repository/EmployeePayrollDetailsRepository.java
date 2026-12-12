package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.EmployeePayrollDetailsEntity;
import java.util.Optional;

public interface EmployeePayrollDetailsRepository extends JdbcRepository<EmployeePayrollDetailsEntity> {
    Optional<EmployeePayrollDetailsEntity> findByCompanyIdAndEmployeeId(String companyId, String employeeId);
}
