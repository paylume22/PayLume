package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeeSalaryRevisionEntity;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeSalaryRevisionRepository extends JpaRepository<EmployeeSalaryRevisionEntity, String> {
    List<EmployeeSalaryRevisionEntity> findAllByCompanyIdAndEmployeeIdOrderByEffectiveFromDesc(String companyId, String employeeId);
    List<EmployeeSalaryRevisionEntity> findAllByCompanyIdAndEmployeeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromAsc(String companyId, String employeeId, LocalDate date);
    Optional<EmployeeSalaryRevisionEntity> findTopByCompanyIdAndEmployeeIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(String companyId, String employeeId, LocalDate date);
    Optional<EmployeeSalaryRevisionEntity> findByIdAndCompanyId(String id, String companyId);
    boolean existsByCompanyIdAndEmployeeId(String companyId, String employeeId);
    boolean existsByCompanyIdAndEmployeeIdAndEffectiveFrom(String companyId, String employeeId, LocalDate effectiveFrom);
}
