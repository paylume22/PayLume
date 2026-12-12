package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeePayrollDetailsChangeRequestEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeePayrollDetailsChangeRequestRepository extends JpaRepository<EmployeePayrollDetailsChangeRequestEntity, String> {
    List<EmployeePayrollDetailsChangeRequestEntity> findAllByCompanyIdAndStatusOrderByRequestedAtAsc(String companyId, String status);
    Optional<EmployeePayrollDetailsChangeRequestEntity> findByIdAndCompanyId(String id, String companyId);
    boolean existsByCompanyIdAndEmployeeIdAndStatus(String companyId, String employeeId, String status);
}
