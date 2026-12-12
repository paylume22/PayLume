package com.paylume.hr.repository;

import com.paylume.hr.entity.EmployeeAdvanceEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeAdvanceRepository extends JpaRepository<EmployeeAdvanceEntity, String> {
    List<EmployeeAdvanceEntity> findAllByCompanyIdOrderByCreatedAtDesc(String companyId);
    List<EmployeeAdvanceEntity> findAllByCompanyIdAndStatusOrderByCreatedAtAsc(String companyId, String status);
    Optional<EmployeeAdvanceEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<EmployeeAdvanceEntity> findByCompanyIdAndPayrollRuleId(String companyId, String payrollRuleId);
}
