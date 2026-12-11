package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollRunItemEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollRunItemRepository extends JpaRepository<PayrollRunItemEntity, String> {
    List<PayrollRunItemEntity> findAllByCompanyIdAndRunIdOrderByEmployeeNameAsc(String companyId, String runId);
    List<PayrollRunItemEntity> findAllByCompanyIdAndRunId(String companyId, String runId);
    Optional<PayrollRunItemEntity> findByCompanyIdAndRunIdAndEmployeeId(String companyId, String runId, String employeeId);
    Optional<PayrollRunItemEntity> findByIdAndCompanyId(String id, String companyId);
    Optional<PayrollRunItemEntity> findByIdAndCompanyIdAndEmployeeId(String id, String companyId, String employeeId);
}
