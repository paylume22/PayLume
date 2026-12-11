package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeePayComponentEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeePayComponentRepository extends JpaRepository<EmployeePayComponentEntity, String> {
    List<EmployeePayComponentEntity> findAllByCompanyIdAndEmployeeIdOrderByComponentTypeAscNameAsc(String companyId, String employeeId);
    List<EmployeePayComponentEntity> findAllByCompanyIdAndEmployeeIdAndActiveTrueAndComponentType(String companyId, String employeeId, String componentType);
    Optional<EmployeePayComponentEntity> findByIdAndCompanyId(String id, String companyId);
}
