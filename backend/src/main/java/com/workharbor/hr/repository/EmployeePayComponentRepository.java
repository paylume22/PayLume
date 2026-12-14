package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.EmployeePayComponentEntity;
import java.util.List;
import java.util.Optional;

public interface EmployeePayComponentRepository extends JdbcRepository<EmployeePayComponentEntity> {
    List<EmployeePayComponentEntity> findAllByCompanyIdAndEmployeeIdOrderByComponentTypeAscNameAsc(String companyId, String employeeId);
    List<EmployeePayComponentEntity> findAllByCompanyIdAndEmployeeIdAndActiveTrueAndComponentType(String companyId, String employeeId, String componentType);
    Optional<EmployeePayComponentEntity> findByIdAndCompanyId(String id, String companyId);
}
