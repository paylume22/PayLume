package com.workharbor.hr.repository;
import com.workharbor.hr.persistence.JdbcRepository;

import com.workharbor.hr.entity.PayrollAdjustmentEntity;
import java.util.List;

public interface PayrollAdjustmentRepository extends JdbcRepository<PayrollAdjustmentEntity> {
    List<PayrollAdjustmentEntity> findAllByCompanyIdAndRunItemIdOrderByCreatedAtAsc(String companyId, String runItemId);
    List<PayrollAdjustmentEntity> findAllByCompanyIdAndRunIdOrderByCreatedAtAsc(String companyId, String runId);
}
