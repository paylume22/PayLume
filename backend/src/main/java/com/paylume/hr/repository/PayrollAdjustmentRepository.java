package com.paylume.hr.repository;
import com.paylume.hr.persistence.JdbcRepository;

import com.paylume.hr.entity.PayrollAdjustmentEntity;
import java.util.List;

public interface PayrollAdjustmentRepository extends JdbcRepository<PayrollAdjustmentEntity> {
    List<PayrollAdjustmentEntity> findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(String companyId, String runItemId);
    List<PayrollAdjustmentEntity> findAllByCompanyIdAndRunIdOrderByCreatedAtAsc(String companyId, String runId);
}
