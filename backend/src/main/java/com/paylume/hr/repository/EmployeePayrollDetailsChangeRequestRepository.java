package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;
import com.paylume.hr.persistence.JdbcForUpdate;

import com.paylume.hr.entity.EmployeePayrollDetailsChangeRequestEntity;
import java.util.List;
import java.util.Optional;

public interface EmployeePayrollDetailsChangeRequestRepository extends JdbcRepository<EmployeePayrollDetailsChangeRequestEntity> {
    List<EmployeePayrollDetailsChangeRequestEntity> findAllByCompanyIdAndStatusOrderByRequestedAtAsc(String companyId, String status);
    Optional<EmployeePayrollDetailsChangeRequestEntity> findByIdAndCompanyId(String id, String companyId);
    @JdbcForUpdate
    Optional<EmployeePayrollDetailsChangeRequestEntity> lockByIdAndCompanyId(String id, String companyId);
    boolean existsByCompanyIdAndEmployeeIdAndStatus(String companyId, String employeeId, String status);
}
