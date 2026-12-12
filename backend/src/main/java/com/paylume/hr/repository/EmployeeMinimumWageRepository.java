package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.EmployeeMinimumWageEntity;
import java.util.List;
import java.util.Optional;

public interface EmployeeMinimumWageRepository extends JdbcRepository<EmployeeMinimumWageEntity> {
    List<EmployeeMinimumWageEntity> findAllByCompanyIdOrderByEmployeeIdAsc(String companyId);
    Optional<EmployeeMinimumWageEntity> findByCompanyIdAndEmployeeId(String companyId, String employeeId);
}
