package com.paylume.hr.repository;

import com.paylume.hr.entity.PayrollAdjustmentEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollAdjustmentRepository extends JpaRepository<PayrollAdjustmentEntity, String> {
    List<PayrollAdjustmentEntity> findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(String companyId, String runItemId);
    List<PayrollAdjustmentEntity> findAllByCompanyIdAndRunIdOrderByCreatedAtAsc(String companyId, String runId);
}
