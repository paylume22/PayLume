package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeePayrollDetailsEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeePayrollDetailsRepository extends JpaRepository<EmployeePayrollDetailsEntity, String> {
    Optional<EmployeePayrollDetailsEntity> findByCompanyIdAndEmployeeId(String companyId, String employeeId);
}
