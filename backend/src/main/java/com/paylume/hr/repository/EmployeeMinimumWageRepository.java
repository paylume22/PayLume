package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeeMinimumWageEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeMinimumWageRepository extends JpaRepository<EmployeeMinimumWageEntity, String> {
    List<EmployeeMinimumWageEntity> findAllByCompanyIdOrderByEmployeeIdAsc(String companyId);
    Optional<EmployeeMinimumWageEntity> findByCompanyIdAndEmployeeId(String companyId, String employeeId);
}
