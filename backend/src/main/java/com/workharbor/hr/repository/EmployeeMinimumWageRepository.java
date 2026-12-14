package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.EmployeeMinimumWageEntity;
import java.util.List;
import java.util.Optional;

public interface EmployeeMinimumWageRepository extends JdbcRepository<EmployeeMinimumWageEntity> {
    List<EmployeeMinimumWageEntity> findAllByCompanyIdOrderByEmployeeIdAsc(String companyId);
    Optional<EmployeeMinimumWageEntity> findByCompanyIdAndEmployeeId(String companyId, String employeeId);
}
