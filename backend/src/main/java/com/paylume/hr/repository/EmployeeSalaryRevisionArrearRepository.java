package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeeSalaryRevisionArrearEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeSalaryRevisionArrearRepository extends JpaRepository<EmployeeSalaryRevisionArrearEntity, String> {
    List<EmployeeSalaryRevisionArrearEntity> findAllByCompanyIdAndEmployeeIdAndAppliedRunIdIsNullOrderByCreatedAtAsc(String companyId, String employeeId);
    List<EmployeeSalaryRevisionArrearEntity> findAllByCompanyIdAndRevisionIdOrderByCreatedAtAsc(String companyId, String revisionId);
}
