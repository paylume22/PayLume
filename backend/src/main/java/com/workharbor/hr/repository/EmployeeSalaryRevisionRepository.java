package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.EmployeeSalaryRevisionEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmployeeSalaryRevisionRepository extends JdbcRepository<EmployeeSalaryRevisionEntity> {
    List<EmployeeSalaryRevisionEntity> findAllByCompanyIdAndEmployeeIdOrderByEffectiveFromDesc(String companyId, String employeeId);
    List<EmployeeSalaryRevisionEntity> findAllByCompanyIdAndEmployeeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromAsc(String companyId, String employeeId, LocalDate date);
    Optional<EmployeeSalaryRevisionEntity> findTopByCompanyIdAndEmployeeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(String companyId, String employeeId, LocalDate date);
    Optional<EmployeeSalaryRevisionEntity> findByIdAndCompanyId(String id, String companyId);
    boolean existsByCompanyIdAndEmployeeId(String companyId, String employeeId);
    boolean existsByCompanyIdAndEmployeeIdAndEffectiveFrom(String companyId, String employeeId, LocalDate effectiveFrom);
}
